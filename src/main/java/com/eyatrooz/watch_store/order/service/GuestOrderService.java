package com.eyatrooz.watch_store.order.service;

import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.error.exception.ApiException;
import com.eyatrooz.watch_store.common.idempotency.IdempotencyKey;
import com.eyatrooz.watch_store.common.idempotency.IdempotencyKeyRepository;
import com.eyatrooz.watch_store.order.dto.request.GuestOrderItemRequest;
import com.eyatrooz.watch_store.order.dto.request.GuestPlaceOrderRequest;
import com.eyatrooz.watch_store.order.dto.response.OrderDetail;
import com.eyatrooz.watch_store.order.dto.response.PlacedOrder;
import com.eyatrooz.watch_store.order.entity.Order;
import com.eyatrooz.watch_store.order.entity.OrderItem;
import com.eyatrooz.watch_store.order.enums.OrderStatus;
import com.eyatrooz.watch_store.order.event.OrderEmailEvent;
import com.eyatrooz.watch_store.order.helpers.OrderPlacementHelper;
import com.eyatrooz.watch_store.order.helpers.OrderThumbnailHelper;
import com.eyatrooz.watch_store.order.helpers.RequestedProduct;
import com.eyatrooz.watch_store.order.repository.OrderRepository;
import com.eyatrooz.watch_store.product.entity.Product;
import com.eyatrooz.watch_store.product.repository.InventoryRepository;
import com.eyatrooz.watch_store.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class GuestOrderService {
    private final IdempotencyKeyRepository idempotencyKeyRepository;

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final OrderThumbnailHelper orderThumbnailHelper;
    private final OrderPlacementHelper orderPlacementHelper;
    private final ApplicationEventPublisher eventPublisher;

    @Value("${app.order.cancel-window-seconds}")
    private int cancelWindowSeconds;

    // An order from a visitor without an account. Any failure undoes everything: stock and order
    @Transactional
    public PlacedOrder placeOrder(UUID idempotencyKey, GuestPlaceOrderRequest request){

        // Idempotency check
        var key = orderPlacementHelper.findOrderByKey(idempotencyKey);
        if(key.isPresent()){
            var existingOrder = key.get();
            return PlacedOrder.from(
                    existingOrder,
                    cancelWindowSeconds,
                    orderThumbnailHelper.thumbnailsOf(List.of(existingOrder)), Map.of());
        }

        // The products come from the guest's browser, so each one is looked up here
        var productIds = request.items().stream().map(GuestOrderItemRequest::productId).toList();
        Map<Long, Product> products = productRepository.findAllById(productIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        var requestedProducts = request.items().stream()
                .map(item -> {
                    var product = products.get(item.productId());
                    if (product == null)
                        throw new ApiException(ErrorType.NOT_FOUND, "Product not found");
                    return new RequestedProduct(product, item.quantity());
                })
                .toList();

        orderPlacementHelper.rejectHiddenProducts(requestedProducts);
        orderPlacementHelper.decreaseStock(requestedProducts);

        var total = orderPlacementHelper.total(requestedProducts);
        var address = request.address();

        var order = Order.builder()
                .guestFullName(request.fullName().trim())
                .guestEmail(request.email())
                .deliveryCity(address.city().trim())
                .deliveryStreet(address.street().trim())
                .deliveryBuildingNumber(orderPlacementHelper.trimToNull(address.buildingNumber()))
                .deliveryNotes(orderPlacementHelper.trimToNull(address.notes()))
                .phone(request.phone().trim())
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

        log.info("------ Guest order placed: id={}, items={}, total={} ------",
                order.getId(), requestedProducts.size(), total);

        return PlacedOrder.from(
                order, cancelWindowSeconds, orderThumbnailHelper.thumbnailsOf(List.of(order)), Map.of());
    }

    // A guest's order by its id
    @Transactional(readOnly = true)
    public OrderDetail getOrder(UUID orderId){
        var order = orderRepository.findByIdAndUserIsNull(orderId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this order"));

        log.info("------ Guest order fetched: id={} ------", orderId);

        return OrderDetail.from(order, orderThumbnailHelper.thumbnailsOf(List.of(order)), Map.of());
    }

    @Transactional
    // The guest cancels their order in the cancel window; the stock of every item is given back
    public OrderDetail cancelOrder(UUID orderId){
        var order = orderRepository.findByIdAndUserIsNull(orderId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this order"));

        // An order created at 12:00:00 with a 10 seconds window can be cancelled until 12:00:10
        var cancelWindowEndsAt = order.getCreatedAt().plusSeconds(cancelWindowSeconds);
        if (Instant.now().isAfter(cancelWindowEndsAt))
            throw new ApiException(ErrorType.CANCEL_WINDOW_CLOSED, "The time to cancel this order has ended");

        // A guest's cancel is saved as CUSTOMER: the only two values are CUSTOMER and OWNER
        order.cancelByCustomer();

        var sorted = order.getItems().stream()
                .sorted(Comparator.comparing(item -> item.getProduct().getId()))
                .toList();

        for (OrderItem item : sorted)
            inventoryRepository.increaseStock(item.getProduct().getId(), item.getQuantity());

        log.info("------ Order cancelled by guest: id={}, items={} ------", orderId, sorted.size());

        return OrderDetail.from(order, orderThumbnailHelper.thumbnailsOf(List.of(order)), Map.of());
    }

    @Transactional
    // The guest confirms their order early, without waiting for the cancel window to end
    public OrderDetail confirmOrder(UUID orderId){
        var order = orderRepository.findByIdAndUserIsNull(orderId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this order"));

        order.confirm();

        // The "order placed" email goes out only after this change is saved
        eventPublisher.publishEvent(new OrderEmailEvent(order.contactEmail(), orderId, OrderStatus.CONFIRMED, order.isGuest()));

        log.info("------ Order confirmed by guest: id={} ------", orderId);

        return OrderDetail.from(order, orderThumbnailHelper.thumbnailsOf(List.of(order)), Map.of());
    }
}
