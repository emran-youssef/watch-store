package com.eyatrooz.watch_store.cart.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.eyatrooz.watch_store.cart.entity.CartItem;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    @Modifying
    @Query("""
            DELETE FROM CartItem ci
            WHERE ci.cart.id IN (SELECT c.id FROM Cart c WHERE c.user.id = :userId)
            AND ci.product.id IN (SELECT oi.product.id FROM OrderItem oi WHERE oi.order.id = :orderId)
            """)
    // Removes from the customer's cart the products that are in the order. Used when the order is confirmed.
    int removeOrderedProducts(@Param("userId") Long userId, @Param("orderId") UUID orderId);
}
