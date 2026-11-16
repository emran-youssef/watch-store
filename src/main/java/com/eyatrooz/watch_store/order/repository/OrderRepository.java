package com.eyatrooz.watch_store.order.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.eyatrooz.watch_store.order.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.eyatrooz.watch_store.order.entity.Order;

public interface OrderRepository extends JpaRepository<Order, UUID> {

    // Scoped by owner so one customer can never read another customer's order
    Optional<Order> findByIdAndUser_Id(UUID id, Long userId);

    // A guest's order (no user), found by its id alone: the id in the link is the secret
    Optional<Order> findByIdAndUserIsNull(UUID id);


    @EntityGraph(attributePaths = {"items", "items.product"})
    // One order with its items and each item's product, all in one query
    Optional<Order> findWithItemsById(UUID id);

    @Query("""
            SELECT o FROM Order o
            WHERE o.user.id = :userId
            AND o.status <> com.eyatrooz.watch_store.order.enums.OrderStatus.CANCELLED
            ORDER BY o.createdAt DESC
            """)
    // The customer's own orders without cancelled ones, newest first, one page at a time
    Page<Order> listCustomerOrders(@Param("userId") Long userId, Pageable pageable);

    @Query("""
            SELECT o FROM Order o
            WHERE o.status = com.eyatrooz.watch_store.order.enums.OrderStatus.PENDING
            AND o.createdAt < :createdBefore
            """)
    // Every PENDING order created before the given time: the orders the auto-confirm job must confirm
    List<Order> findOrdersToAutoConfirm(@Param("createdBefore") Instant createdBefore);


    @Query("""
           SELECT o FROM Order o
           WHERE o.status = :status
           AND (o.cancelledBy IS NULL OR o.cancelledBy = com.eyatrooz.watch_store.order.enums.CancelledBy.OWNER)
           ORDER BY o.createdAt DESC
           """)
    // Orders with the given status, newest first; never ones the customer cancelled
    Page<Order> listOrdersByStatus(Pageable pageable, @Param("status") OrderStatus status);

    @Query("""
           SELECT o FROM Order o
           WHERE o.status = :status
           AND (o.cancelledBy IS NULL OR o.cancelledBy = com.eyatrooz.watch_store.order.enums.CancelledBy.OWNER)
           AND (
               o.phone LIKE CONCAT('%', :searchText, '%')
               OR EXISTS (
                   SELECT i FROM OrderItem i
                   WHERE i.order = o
                   AND LOWER(i.product.brand) LIKE LOWER(CONCAT('%', :searchText, '%'))))
           ORDER BY o.createdAt DESC
           """)
    // Orders with the given status whose phone or a product brand matches, newest first
    Page<Order> search(@Param("searchText") String searchText, @Param("status") OrderStatus status, Pageable pageable);


    @Query("""
            SELECT COUNT(o) FROM Order o
            WHERE o.status = :status
            AND (o.cancelledBy IS NULL OR o.cancelledBy = com.eyatrooz.watch_store.order.enums.CancelledBy.OWNER)
            """)
    // How many orders have the given status, never ones the customer cancelled: for the owner dashboard badges
    Long countOrders(@Param("status") OrderStatus status);


}
