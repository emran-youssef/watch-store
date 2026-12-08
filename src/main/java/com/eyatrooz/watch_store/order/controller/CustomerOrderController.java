package com.eyatrooz.watch_store.order.controller;

import com.eyatrooz.watch_store.common.dto.PageResponse;
import com.eyatrooz.watch_store.security.CurrentUserId;
import com.eyatrooz.watch_store.security.ratelimit.RateLimitProperties;
import com.eyatrooz.watch_store.security.ratelimit.RateLimiter;
import com.eyatrooz.watch_store.order.dto.response.OrderDetail;
import com.eyatrooz.watch_store.order.dto.response.OrderSummary;
import com.eyatrooz.watch_store.order.dto.response.PlacedOrder;
import com.eyatrooz.watch_store.order.dto.request.PlaceOrderRequest;
import com.eyatrooz.watch_store.order.service.CustomerOrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/orders")
public class CustomerOrderController {

    private final CustomerOrderService orderService;

    private final RateLimiter rateLimiter;
    private final RateLimitProperties limits;

    @PostMapping
    public ResponseEntity<PlacedOrder> placeOrder(
            @CurrentUserId Long userId,
            @RequestHeader("Idempotency-Key") UUID idempotencyKey,
            @Valid @RequestBody PlaceOrderRequest request){

        rateLimiter.check("customer-order:" + userId, limits.customerOrder());
        return ResponseEntity.status(HttpStatus.CREATED).body(
                orderService.placeOrder(userId, idempotencyKey, request));
    }

    @GetMapping
    public ResponseEntity<PageResponse<OrderSummary>> list(
            @CurrentUserId Long userId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "5") int size){
        return ResponseEntity.ok(orderService.listOrders(userId, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderDetail> get(@PathVariable UUID id, @CurrentUserId Long userId){
        return ResponseEntity.ok(orderService.getOrder(userId, id));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<OrderDetail> cancel(@PathVariable UUID id, @CurrentUserId Long userId){
        return ResponseEntity.ok(orderService.cancelOrder(id, userId));
    }

    @PostMapping("/{id}/confirm")
    public ResponseEntity<OrderDetail> confirm(@PathVariable UUID id, @CurrentUserId Long userId){
        return ResponseEntity.ok(orderService.confirmOrder(id, userId));
    }
}
