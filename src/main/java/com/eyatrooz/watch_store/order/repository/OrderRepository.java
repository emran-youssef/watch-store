package com.eyatrooz.watch_store.order.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.eyatrooz.watch_store.order.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.eyatrooz.watch_store.order.entity.Order;
import com.eyatrooz.watch_store.order.enums.CancelledBy;

public interface OrderRepository extends JpaRepository<Order, UUID> {

    // Scoped by owner so one customer can never read another customer's order
    Optional<Order> findByIdAndUser_Id(UUID id, Long userId);

    // A guest's order (no user), found by its id alone: the id in the link is the secret
    Optional<Order> findByIdAndUserIsNull(UUID id);

    @Query("""
            SELECT o FROM Order o
            WHERE o.user.id = :userId
            ORDER BY o.createdAt DESC
            """)
    // The customer's own orders, newest first, one page at a time
    Page<Order> listCustomerOrders(@Param("userId") Long userId, Pageable pageable);

    @Modifying
    @Query("""
            UPDATE Order o
            SET o.status = com.eyatrooz.watch_store.order.enums.OrderStatus.CANCELLED,
                o.cancelledBy = :cancelledBy
            WHERE o.id = :orderId
            AND o.status = com.eyatrooz.watch_store.order.enums.OrderStatus.PENDING
            """)
    // Cancels the order only if it is still PENDING. Returns 1 if it was cancelled, 0 if it was not PENDING anymore.
    int cancelIfPending(@Param("orderId") UUID orderId, @Param("cancelledBy") CancelledBy cancelledBy);

    @Modifying
    @Query("""
            UPDATE Order o
            SET o.status = com.eyatrooz.watch_store.order.enums.OrderStatus.CONFIRMED
            WHERE o.id = :orderId
            AND o.status = com.eyatrooz.watch_store.order.enums.OrderStatus.PENDING
            """)
    // Confirms the order only if it is still PENDING. Returns 1 if it was confirmed, 0 if it was not PENDING anymore.
    int confirmIfPending(@Param("orderId") UUID orderId);

    @Query("""
            SELECT o FROM Order o
            WHERE o.status = com.eyatrooz.watch_store.order.enums.OrderStatus.PENDING
            AND o.createdAt < :createdBefore
            """)
    // Every PENDING order created before the given time: the orders the auto-confirm job must confirm
    List<Order> findOrdersToAutoConfirm(@Param("createdBefore") Instant createdBefore);


    @Query("""
           SELECT o FROM Order o WHERE o.status = :status 
           ORDER BY o.createdAt DESC
           """)
    // Every order with the given status (customer and guest), newest first, one page at a time
    Page<Order> listOrdersByStatus(Pageable pageable, @Param("status") OrderStatus status);


}
