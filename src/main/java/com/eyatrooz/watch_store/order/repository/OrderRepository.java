package com.eyatrooz.watch_store.order.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.eyatrooz.watch_store.order.entity.Order;

public interface OrderRepository extends JpaRepository<Order, UUID> {
}
