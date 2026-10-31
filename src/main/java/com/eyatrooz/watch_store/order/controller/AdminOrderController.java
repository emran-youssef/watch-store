package com.eyatrooz.watch_store.order.controller;

import com.eyatrooz.watch_store.common.dto.PageResponse;
import com.eyatrooz.watch_store.order.dto.request.ChangeOrderStatusRequest;
import com.eyatrooz.watch_store.order.dto.response.AdminOrderCounts;
import com.eyatrooz.watch_store.order.dto.response.AdminOrderDetail;
import com.eyatrooz.watch_store.order.dto.response.AdminOrderSummary;
import com.eyatrooz.watch_store.order.enums.OrderStatus;
import com.eyatrooz.watch_store.order.service.AdminOrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/orders")
public class AdminOrderController {

    private final AdminOrderService adminOrderService;

    @GetMapping
    public ResponseEntity<PageResponse<AdminOrderSummary>> list(
            @RequestParam OrderStatus status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "5") int size){
        return ResponseEntity.ok(adminOrderService.listOrders(page, size, status));
    }

    @GetMapping("/search")
    public ResponseEntity<PageResponse<AdminOrderSummary>> search(
            @RequestParam OrderStatus status, @RequestParam String searchText,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "5") int size){
        return ResponseEntity.ok(adminOrderService.search(searchText, status, page, size));
    }

    @GetMapping("/counts")
    public ResponseEntity<AdminOrderCounts> counts(){
        return ResponseEntity.ok(adminOrderService.countOrders());
    }

    @GetMapping("/{id}")
    public ResponseEntity<AdminOrderDetail> get(@PathVariable UUID id){
        return ResponseEntity.ok(adminOrderService.getOrder(id));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<AdminOrderDetail> cancel(@PathVariable UUID id){
        return ResponseEntity.ok(adminOrderService.cancelOrder(id));
    }

    @PostMapping("/{id}/status")
    public ResponseEntity<AdminOrderDetail> changeStatus(
            @PathVariable UUID id, @Valid @RequestBody ChangeOrderStatusRequest request){
        return ResponseEntity.ok(adminOrderService.changeStatus(id, request));
    }
}
