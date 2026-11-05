package com.eyatrooz.watch_store.order.event;

import com.eyatrooz.watch_store.order.enums.OrderStatus;

import java.util.UUID;

// Tells the customer or guest about an order change; the email goes out after the change is saved
public record OrderEmailEvent(String email, UUID orderId, OrderStatus status) {
}
