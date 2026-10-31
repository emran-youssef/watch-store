package com.eyatrooz.watch_store.order.dto.response;

public record AdminOrderCounts(
        Long confirmed, Long outForDelivery, Long delivered, Long cancelled
) {
}
