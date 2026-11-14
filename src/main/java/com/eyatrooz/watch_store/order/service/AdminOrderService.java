package com.eyatrooz.watch_store.order.service;

import com.eyatrooz.watch_store.common.dto.PageResponse;
import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.error.exception.ApiException;
import com.eyatrooz.watch_store.order.dto.request.ChangeOrderStatusRequest;
import com.eyatrooz.watch_store.order.dto.response.AdminOrderCounts;
import com.eyatrooz.watch_store.order.dto.response.AdminOrderDetail;
import com.eyatrooz.watch_store.order.dto.response.AdminOrderSummary;
import com.eyatrooz.watch_store.order.entity.Order;
import com.eyatrooz.watch_store.order.entity.OrderItem;
import com.eyatrooz.watch_store.order.enums.CancelledBy;
import com.eyatrooz.watch_store.order.enums.OrderStatus;
import com.eyatrooz.watch_store.order.event.OrderEmailEvent;
import com.eyatrooz.watch_store.order.helpers.OrderThumbnailHelper;
import com.eyatrooz.watch_store.order.repository.OrderRepository;
import com.eyatrooz.watch_store.product.helpers.PageRequests;
import com.eyatrooz.watch_store.product.repository.InventoryRepository;
import com.eyatrooz.watch_store.user.entity.Profile;
import com.eyatrooz.watch_store.user.entity.User;
import com.eyatrooz.watch_store.user.repository.ProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminOrderService {

    private final OrderRepository orderRepository;
    private final InventoryRepository inventoryRepository;
    private final OrderThumbnailHelper orderThumbnailHelper;
    private final ApplicationEventPublisher eventPublisher;
    private final ProfileRepository profileRepository;


    @Transactional(readOnly = true)
    // The owner's orders with the given status (customer and guest), newest first, one page at a time
    public PageResponse<AdminOrderSummary> listOrders(int page, int size, OrderStatus status){
        // The owner never sees an order that is still PENDING
        if (status == OrderStatus.PENDING) {
            throw new ApiException(ErrorType.VALIDATION_FAILED,
                    "Pending orders can't be listed. An order shows here once it is confirmed.");
        }

        var orders = orderRepository.listOrdersByStatus(PageRequests.of(page, size, Sort.unsorted()), status);

        log.info("------ Owner orders listed: status={}, page={}, size={}, count={} ------",
                status, page, size, orders.getNumberOfElements());

        var thumbnails = orderThumbnailHelper.thumbnailsOf(orders.getContent());
        var profiles = profilesOf(orders.getContent());

        return PageResponse.from(orders.map(order -> AdminOrderSummary.from(order, thumbnails, profiles)));
    }


    @Transactional(readOnly = true)
    // The owner searches one status page by phone or brand, newest first
    public PageResponse<AdminOrderSummary> search(String searchText, OrderStatus status, int page, int size){
        // The owner never sees an order that is still PENDING
        if (status == OrderStatus.PENDING) {
            throw new ApiException(ErrorType.VALIDATION_FAILED,
                    "Pending orders can't be searched. An order shows here once it is confirmed.");
        }

        var text = searchText == null ? "" : searchText.trim();
        if (text.isEmpty()) {
            throw new ApiException(ErrorType.VALIDATION_FAILED, "Please enter a phone number or brand to search for");
        }

        var orders = orderRepository.search(text, status, PageRequests.of(page, size, Sort.unsorted()));

        log.info("------ Owner orders searched: status={}, page={}, size={}, count={} ------",
                status, page, size, orders.getNumberOfElements());

        var thumbnails = orderThumbnailHelper.thumbnailsOf(orders.getContent());
        var profiles = profilesOf(orders.getContent());

        return PageResponse.from(orders.map(order -> AdminOrderSummary.from(order, thumbnails, profiles)));
    }


    @Transactional(readOnly = true)
    // One order the owner may see
    public AdminOrderDetail getOrder(UUID orderId){
        var order = orderRepository.findById(orderId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this order"));

        // The owner never sees a PENDING order or one the customer cancelled
        if (order.getStatus() == OrderStatus.PENDING || order.getCancelledBy() == CancelledBy.CUSTOMER)
            throw new ApiException(ErrorType.NOT_FOUND, "Couldn't find this order");

        log.info("------ Order fetched by owner: id={} ------", orderId);

        return AdminOrderDetail.from(order, orderThumbnailHelper.thumbnailsOf(List.of(order)), profilesOf(List.of(order)));
    }


    @Transactional
    // The owner cancels an order; only a CONFIRMED order can be cancelled, and the stock of every item is given back
    public AdminOrderDetail cancelOrder(UUID orderId){
        var order = orderRepository.findById(orderId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this order"));

        // The owner never sees a PENDING order or one the customer or guest cancelled
        if (order.getStatus() == OrderStatus.PENDING || order.getCancelledBy() == CancelledBy.CUSTOMER)
            throw new ApiException(ErrorType.NOT_FOUND, "Couldn't find this order");

        // Saved to the database when the transaction ends
        order.cancelByOwner();

        var sorted = order.getItems().stream()
                .sorted(Comparator.comparing(item -> item.getProduct().getId()))
                .toList();

        for (OrderItem item : sorted)
            inventoryRepository.increaseStock(item.getProduct().getId(), item.getQuantity());

        // The customer or guest gets a "cancelled" email only after this change is saved
        eventPublisher.publishEvent(new OrderEmailEvent(order.contactEmail(), orderId, OrderStatus.CANCELLED, order.isGuest()));

        log.info("------ Order cancelled by owner: id={}, items={} ------", orderId, sorted.size());

        return AdminOrderDetail.from(order, orderThumbnailHelper.thumbnailsOf(List.of(order)), profilesOf(List.of(order)));
    }


    @Transactional
    // The owner moves an order forward: out for delivery, then delivered
    public AdminOrderDetail changeStatus(UUID orderId, ChangeOrderStatusRequest request){
        var order = orderRepository.findById(orderId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this order"));

        // The owner never sees a PENDING order or one the customer cancelled
        if (order.getStatus() == OrderStatus.PENDING || order.getCancelledBy() == CancelledBy.CUSTOMER)
            throw new ApiException(ErrorType.NOT_FOUND, "Couldn't find this order");

        var status = request.status();

        // Saved to the database when the transaction ends
        switch (status) {
            case OUT_FOR_DELIVERY -> order.sendOutForDelivery();
            case DELIVERED -> order.markDelivered();
            default -> throw new ApiException(ErrorType.VALIDATION_FAILED,
                    "An order can only be sent out for delivery or marked as delivered");
        }

        // The customer or guest gets an email only after this change is saved
        eventPublisher.publishEvent(new OrderEmailEvent(order.contactEmail(), orderId, status, order.isGuest()));

        log.info("------ Order status changed by owner: id={}, status={} ------", orderId, status);

        return AdminOrderDetail.from(order, orderThumbnailHelper.thumbnailsOf(List.of(order)), profilesOf(List.of(order)));
    }

    @Transactional(readOnly = true)
    // The order count of each status for the owner dashboard badges; never PENDING
    public AdminOrderCounts countOrders(){

        Long confirmed = orderRepository.countOrders(OrderStatus.CONFIRMED);
        Long outForDelivery = orderRepository.countOrders(OrderStatus.OUT_FOR_DELIVERY);
        Long delivered = orderRepository.countOrders(OrderStatus.DELIVERED);
        Long cancelled = orderRepository.countOrders(OrderStatus.CANCELLED);

        log.info("------ Owner order counts: confirmed={}, outForDelivery={}, delivered={}, cancelled={} ------",
                confirmed, outForDelivery, delivered, cancelled);

        return new AdminOrderCounts(confirmed, outForDelivery, delivered, cancelled);

    }

    // The profiles of the customers on this page, by user id; guest orders are skipped
    private Map<Long, Profile> profilesOf(List<Order> orders){
        var userIds = orders.stream()
                .map(Order::getUser)
                .filter(Objects::nonNull)
                .map(User::getId)
                .collect(Collectors.toSet());

        if (userIds.isEmpty()) return Map.of();

        return profileRepository.findAllByUserIds(userIds).stream()
                .collect(Collectors.toMap(Profile::getUserId, Function.identity()));
    }
}
