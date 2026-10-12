package com.eyatrooz.watch_store.order.service;

import com.eyatrooz.watch_store.cart.repository.CartItemRepository;
import com.eyatrooz.watch_store.cart.repository.CartRepository;
import com.eyatrooz.watch_store.common.dto.PageResponse;
import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.error.exception.ApiException;
import com.eyatrooz.watch_store.order.dto.response.OrderDetail;
import com.eyatrooz.watch_store.order.dto.response.OrderSummary;
import com.eyatrooz.watch_store.order.dto.response.PlacedOrder;
import com.eyatrooz.watch_store.order.dto.request.PlaceOrderRequest;
import com.eyatrooz.watch_store.order.entity.Order;
import com.eyatrooz.watch_store.order.entity.OrderItem;
import com.eyatrooz.watch_store.order.enums.CancelledBy;
import com.eyatrooz.watch_store.order.helpers.OrderPlacementHelper;
import com.eyatrooz.watch_store.order.helpers.RequestedProduct;
import com.eyatrooz.watch_store.order.repository.OrderRepository;
import com.eyatrooz.watch_store.product.helpers.PageRequests;
import com.eyatrooz.watch_store.product.repository.InventoryRepository;
import com.eyatrooz.watch_store.user.repository.AddressRepository;
import com.eyatrooz.watch_store.user.repository.ProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerOrderService {

    private final CartRepository cartRepository;
    private final OrderRepository orderRepository;
    private final ProfileRepository profileRepository;
    private final AddressRepository addressRepository;
    private final CartItemRepository cartItemRepository;
    private final InventoryRepository inventoryRepository;
    private final OrderPlacementHelper orderPlacementHelper;

    @Value("${app.order.cancel-window-seconds}")
    private int cancelWindowSeconds;

    @Transactional
    // Turns the customer's cart into an order.
    public PlacedOrder placeOrder(Long userId, PlaceOrderRequest request){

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

        // Only a new address can be saved; a picked one is already in the customer's addresses
        if (request.newAddress() != null && Boolean.TRUE.equals(request.saveAddress()))
            addressRepository.save(address);

        if (Boolean.TRUE.equals(request.savePhone()))
            profile.setPhone(phone);

        log.info("------ Order placed: id={}, userId={}, items={}, total={} ------",
                order.getId(), userId, requestedProducts.size(), total);

        return PlacedOrder.from(order, cancelWindowSeconds);
    }

    // One of the customer's own orders
    @Transactional(readOnly = true)
    public OrderDetail getOrder(Long userId, UUID orderId){
        var order = orderRepository.findByIdAndUser_Id(orderId, userId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this order"));

        log.info("------ Order fetched: id={}, userId={} ------", orderId, userId);

        return OrderDetail.from(order);
    }

    // The customer's own orders, newest first, one page at a time
    @Transactional(readOnly = true)
    public PageResponse<OrderSummary> listOrders(Long userId, int page, int size){
        var orders = orderRepository.listCustomerOrders(userId, PageRequests.of(page, size, Sort.unsorted()));

        log.info("------ Orders listed: userId={}, page={}, size={}, count={} ------",
                userId, page, size, orders.getNumberOfElements());

        return PageResponse.from(orders.map(OrderSummary::from));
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

        int cancelled = orderRepository.cancelIfPending(orderId, CancelledBy.CUSTOMER);
        if (cancelled == 0)
            throw new ApiException(ErrorType.INVALID_STATUS_TRANSITION, "This order can no longer be cancelled");

        order.markCancelled(CancelledBy.CUSTOMER);

        var sorted = order.getItems().stream()
                .sorted(Comparator.comparing(item -> item.getProduct().getId()))
                .toList();

        for (OrderItem item : sorted)
            inventoryRepository.increaseStock(item.getProduct().getId(), item.getQuantity());

        log.info("------ Order cancelled by customer: id={}, userId={}, items={} ------",
                orderId, userId, sorted.size());

        return OrderDetail.from(order);
    }

    @Transactional
    // The customer confirms their own order early, without waiting for the cancel window to end
    public OrderDetail confirmOrder(UUID orderId, Long userId){
        var order = orderRepository.findByIdAndUser_Id(orderId, userId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this order"));

        int confirmed = orderRepository.confirmIfPending(orderId);
        if (confirmed == 0)
            throw new ApiException(ErrorType.INVALID_STATUS_TRANSITION, "This order can no longer be confirmed");

        order.markConfirmed();

        // Only the products of this order leave the cart; anything added during the cancel window stays
        cartItemRepository.removeOrderedProducts(userId, orderId);

        log.info("------ Order confirmed by customer: id={}, userId={} ------", orderId, userId);

        return OrderDetail.from(order);
    }
}
