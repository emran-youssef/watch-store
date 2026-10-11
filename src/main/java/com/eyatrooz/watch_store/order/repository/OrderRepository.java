package com.eyatrooz.watch_store.order.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.eyatrooz.watch_store.order.entity.Order;

public interface OrderRepository extends JpaRepository<Order, UUID> {

    // Scoped by owner so one customer can never read another customer's order
    Optional<Order> findByIdAndUser_Id(UUID id, Long userId);

    // A guest's order (no user), found by its id alone: the id in the link is the secret
    Optional<Order> findByIdAndUserIsNull(UUID id);

    // The customer's own orders, newest first, one page at a time
    @Query("""
            SELECT o FROM Order o
            WHERE o.user.id = :userId
            ORDER BY o.createdAt DESC
            """)
    Page<Order> listCustomerOrders(@Param("userId") Long userId, Pageable pageable);
}
