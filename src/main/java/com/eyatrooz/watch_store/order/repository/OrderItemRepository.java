package com.eyatrooz.watch_store.order.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.eyatrooz.watch_store.order.entity.OrderItem;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
}
