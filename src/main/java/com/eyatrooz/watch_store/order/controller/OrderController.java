package com.eyatrooz.watch_store.order.controller;

import com.eyatrooz.watch_store.common.dto.PageResponse;
import com.eyatrooz.watch_store.order.dto.OrderDetail;
import com.eyatrooz.watch_store.order.dto.OrderSummary;
import com.eyatrooz.watch_store.order.dto.PlaceOrderRequest;
import com.eyatrooz.watch_store.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<OrderDetail> placeOrder(
            @RequestParam Long userId, @Valid @RequestBody PlaceOrderRequest request){
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.placeOrder(userId, request));
    }

    @GetMapping
    public ResponseEntity<PageResponse<OrderSummary>> list(
            @RequestParam Long userId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "12") int size){
        return ResponseEntity.ok(orderService.listOrders(userId, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderDetail> get(@PathVariable UUID id, @RequestParam Long userId){
        return ResponseEntity.ok(orderService.getOrder(userId, id));
    }
}
