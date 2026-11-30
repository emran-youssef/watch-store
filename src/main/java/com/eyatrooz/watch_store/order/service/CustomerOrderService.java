package com.eyatrooz.watch_store.order.service;

import com.eyatrooz.watch_store.cart.repository.CartItemRepository;
import com.eyatrooz.watch_store.cart.repository.CartRepository;
import com.eyatrooz.watch_store.common.dto.PageResponse;
import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.error.exception.ApiException;
import com.eyatrooz.watch_store.common.idempotency.IdempotencyKey;
import com.eyatrooz.watch_store.common.idempotency.IdempotencyKeyRepository;
import com.eyatrooz.watch_store.order.dto.response.OrderDetail;
import com.eyatrooz.watch_store.order.dto.response.OrderSummary;
import com.eyatrooz.watch_store.order.dto.response.PlacedOrder;
import com.eyatrooz.watch_store.order.dto.request.PlaceOrderRequest;
import com.eyatrooz.watch_store.order.entity.Order;
import com.eyatrooz.watch_store.order.entity.OrderItem;
import com.eyatrooz.watch_store.order.enums.OrderStatus;
import com.eyatrooz.watch_store.order.event.OrderEmailEvent;
import com.eyatrooz.watch_store.order.helpers.OrderPlacementHelper;
import com.eyatrooz.watch_store.order.helpers.OrderThumbnailHelper;
import com.eyatrooz.watch_store.order.helpers.RequestedProduct;
import com.eyatrooz.watch_store.order.repository.OrderRepository;
import com.eyatrooz.watch_store.product.helpers.PageRequests;
import com.eyatrooz.watch_store.product.repository.InventoryRepository;
import com.eyatrooz.watch_store.user.repository.AddressRepository;
import com.eyatrooz.watch_store.user.entity.Profile;
import com.eyatrooz.watch_store.user.repository.ProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerOrderService {

    private final IdempotencyKeyRepository idempotencyKeyRepository;

    private final CartRepository cartRepository;
    private final OrderRepository orderRepository;
    private final ProfileRepository profileRepository;
    private final AddressRepository addressRepository;
    private final CartItemRepository cartItemRepository;
    private final InventoryRepository inventoryRepository;
    private final OrderThumbnailHelper orderThumbnailHelper;
    private final OrderPlacementHelper orderPlacementHelper;

    private final ApplicationEventPublisher eventPublisher;

    @Value("${app.order.cancel-window-seconds}")
    private int cancelWindowSeconds;

    @Transactional
    // Turns the customer's cart into an order.
    public PlacedOrder placeOrder(Long userId, UUID idempotencyKey, PlaceOrderRequest request){

        // Same key sent again: return the order it already made
        var savedOrder = orderPlacementHelper.findOrderByKey(idempotencyKey);
        if (savedOrder.isPresent()) {
            var existingOrder = savedOrder.get();
            return PlacedOrder.from(
                    existingOrder, cancelWindowSeconds,
                    orderThumbnailHelper.thumbnailsOf(List.of(existingOrder)), profileOf(userId));
        }

        var profile = profileRepository.findById(userId)
                .orElseThrow(()-> new ApiException(
                        ErrorType.PROFILE_REQUIRED, "Please complete your profile before placing an order"));

        var user = profile.getUser();

        var cart = cartRepository.findByUserId(userId)
                .filter(existingCart -> !existingCart.getItems().isEmpty())
                .orElseThrow(()-> new ApiException(ErrorType.EMPTY_CART, "Your cart is empty"));

        var requestedProducts = cart.getItems().stream()
                .map(cartItem -> new RequestedProduct(cartItem.getProduct(), cartItem.getQuantity()))
                .toList();

        orderPlacementHelper.rejectHiddenProducts(requestedProducts);

        var address = orderPlacementHelper.getDeliveryAddress(user, userId, request);

        orderPlacementHelper.decreaseStock(requestedProducts);

        var total = orderPlacementHelper.total(requestedProducts);
        var phone = request.phone().trim();

        var order = Order.builder()
                .user(user)
                .deliveryCity(address.getCity())
                .deliveryStreet(address.getStreet())
                .deliveryBuildingNumber(address.getBuildingNumber())
                .deliveryNotes(address.getNotes())
                .phone(phone)
                .total(total)
                .build();

        orderPlacementHelper.addItems(order, requestedProducts);

        // Saves the order and its items
        orderRepository.save(order);

        // Links the key to the new order, so a repeated request finds it
        try {
            idempotencyKeyRepository.saveAndFlush(IdempotencyKey.create(idempotencyKey, order));
        } catch (DataIntegrityViolationException ex) {
            // Another request with the same key saved it first: this one is undone
            throw new ApiException(ErrorType.ORDER_IN_PROGRESS, "Your order is already being placed");
        }

        // Only a new address can be saved; a picked one is already in the customer's addresses
        if (request.newAddress() != null && Boolean.TRUE.equals(request.saveAddress()))
            addressRepository.save(address);

        if (Boolean.TRUE.equals(request.savePhone()))
            profile.setPhone(phone);

        log.info("------ Order placed: id={}, userId={}, items={}, total={} ------",
                order.getId(), userId, requestedProducts.size(), total);

        return PlacedOrder.from(order,
                cancelWindowSeconds,
                orderThumbnailHelper.thumbnailsOf(List.of(order)), profileOf(userId));
    }

    // One of the customer's own orders
    @Transactional(readOnly = true)
    public OrderDetail getOrder(Long userId, UUID orderId){
        var order = orderRepository.findByIdAndUser_Id(orderId, userId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this order"));

        log.info("------ Order fetched: id={}, userId={} ------", orderId, userId);

        return OrderDetail.from(order, orderThumbnailHelper.thumbnailsOf(List.of(order)), profileOf(userId));
    }

    // The customer's own orders, newest first, one page at a time
    @Transactional(readOnly = true)
    public PageResponse<OrderSummary> listOrders(Long userId, int page, int size){
        var orders = orderRepository.listCustomerOrders(userId, PageRequests.of(page, size, Sort.unsorted()));

        log.info("------ Orders listed: userId={}, page={}, size={}, count={} ------",
                userId, page, size, orders.getNumberOfElements());

        var thumbnails = orderThumbnailHelper.thumbnailsOf(orders.getContent());

        return PageResponse.from(orders.map(order -> OrderSummary.from(order, thumbnails)));
    }

    @Transactional
    // The customer cancels their own order in the cancel window; the stock of every item is given back
    public OrderDetail cancelOrder(UUID orderId, Long userId){
        var order = orderRepository.findByIdAndUser_Id(orderId, userId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this order"));

        // An order created at 12:00:00 with a 10 seconds window can be cancelled until 12:00:10
        var cancelWindowEndsAt = order.getCreatedAt().plusSeconds(cancelWindowSeconds);
        if (Instant.now().isAfter(cancelWindowEndsAt))
            throw new ApiException(ErrorType.CANCEL_WINDOW_CLOSED, "The time to cancel this order has ended");

        order.cancelByCustomer();

        var sorted = order.getItems().stream()
                .sorted(Comparator.comparing(item -> item.getProduct().getId())).toList();

        for (OrderItem item : sorted)
            inventoryRepository.increaseStock(item.getProduct().getId(), item.getQuantity());

        log.info("------ Order cancelled by customer: id={}, userId={}, items={} ------",
                orderId, userId, sorted.size());

        return OrderDetail.from(order, orderThumbnailHelper.thumbnailsOf(List.of(order)), profileOf(userId));
    }

    @Transactional
    // The customer confirms their own order early, without waiting for the cancel window to end
    public OrderDetail confirmOrder(UUID orderId, Long userId){
        var order = orderRepository.findByIdAndUser_Id(orderId, userId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this order"));

        order.confirm();

        // Only the products of this order leave the cart; anything added during the cancel window stays
        cartItemRepository.removeOrderedProducts(userId, orderId);

        // The "order placed" email goes out only after this change is saved
        eventPublisher.publishEvent(new OrderEmailEvent(order.contactEmail(), orderId, OrderStatus.CONFIRMED, order.isGuest()));

        log.info("------ Order confirmed by customer: id={}, userId={} ------", orderId, userId);

        return OrderDetail.from(order, orderThumbnailHelper.thumbnailsOf(List.of(order)), profileOf(userId));
    }

    // The customer's profile as a map for OrderDetail; empty if they have no profile
    private Map<Long, Profile> profileOf(Long userId){
        return profileRepository.findById(userId)
                .map(profile -> Map.of(userId, profile))
                .orElse(Map.of());
    }
}
