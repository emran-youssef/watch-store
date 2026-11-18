package com.eyatrooz.watch_store.order.controller;

import com.eyatrooz.watch_store.security.ratelimit.ClientIp;
import com.eyatrooz.watch_store.security.ratelimit.RateLimitProperties;
import com.eyatrooz.watch_store.security.ratelimit.RateLimiter;
import com.eyatrooz.watch_store.order.dto.request.GuestPlaceOrderRequest;
import com.eyatrooz.watch_store.order.dto.response.OrderDetail;
import com.eyatrooz.watch_store.order.dto.response.PlacedOrder;
import com.eyatrooz.watch_store.order.service.GuestOrderService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

// Orders from visitors without an account: no userId and, later, no login
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/guest/orders")
public class GuestOrderController {

    private final RateLimiter rateLimiter;
    private final RateLimitProperties limits;
    private final GuestOrderService guestOrderService;

    @PostMapping
    public ResponseEntity<PlacedOrder> placeOrder(
            @RequestHeader("Idempotency-Key") UUID idempotencyKey,
            @Valid @RequestBody GuestPlaceOrderRequest request,
            HttpServletRequest http){
        rateLimiter.check("guest-order:" + ClientIp.from(http), limits.guestOrder());
        return ResponseEntity.status(HttpStatus.CREATED).body(guestOrderService.placeOrder(idempotencyKey, request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderDetail> get(@PathVariable UUID id){
        return ResponseEntity.ok(guestOrderService.getOrder(id));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<OrderDetail> cancel(@PathVariable UUID id){
        return ResponseEntity.ok(guestOrderService.cancelOrder(id));
    }

    @PostMapping("/{id}/confirm")
    public ResponseEntity<OrderDetail> confirm(@PathVariable UUID id){
        return ResponseEntity.ok(guestOrderService.confirmOrder(id));
    }
}
