package com.eyatrooz.watch_store.order.controller;

import com.eyatrooz.watch_store.common.dto.PageResponse;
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

    @PostMapping
    public ResponseEntity<PlacedOrder> placeOrder(
            @RequestParam Long userId, @Valid @RequestBody PlaceOrderRequest request){
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.placeOrder(userId, request));
    }

    @GetMapping
    public ResponseEntity<PageResponse<OrderSummary>> list(
            @RequestParam Long userId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "5") int size){
        return ResponseEntity.ok(orderService.listOrders(userId, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderDetail> get(@PathVariable UUID id, @RequestParam Long userId){
        return ResponseEntity.ok(orderService.getOrder(userId, id));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<OrderDetail> cancel(@PathVariable UUID id, @RequestParam Long userId){
        return ResponseEntity.ok(orderService.cancelOrder(id, userId));
    }

    @PostMapping("/{id}/confirm")
    public ResponseEntity<OrderDetail> confirm(@PathVariable UUID id, @RequestParam Long userId){
        return ResponseEntity.ok(orderService.confirmOrder(id, userId));
    }
}
