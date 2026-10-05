package com.eyatrooz.watch_store.product.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.eyatrooz.watch_store.product.entity.Inventory;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    // One product's inventory row with its product joined in; hidden products are skipped
    @Query(value = """
            SELECT i FROM Inventory i
            WHERE i.product.id = :id AND i.product.isHidden = FALSE
            """)
    @EntityGraph(attributePaths = "product")
    Optional<Inventory> findAvailableInventory(@Param("id") Long productId);

    // Only products that are in stock (quantity above zero), each with its product joined in
    @Query(value = """
            SELECT i FROM Inventory i JOIN FETCH i.product p
            WHERE i.quantity > 0
            AND p.isHidden = FALSE
            """)
    Page<Inventory> listAvailableProducts(Pageable pageable);

    // In-stock products whose name or brand contains the text, ignoring case, each with its product joined in
    @Query("""
            SELECT i FROM Inventory i JOIN FETCH i.product p
            WHERE i.quantity > 0 AND p.isHidden = FALSE
                 AND (
                 LOWER(p.name) LIKE LOWER(CONCAT('%', :text, '%'))
                 OR LOWER(p.brand) LIKE LOWER(CONCAT('%', :text, '%'))
                 )
            """)
    Page<Inventory> search(@Param("text") String text, Pageable pageable);

    // In-stock products of one brand (exact name, ignoring case), each with its product joined in
    @Query("""
            SELECT i FROM Inventory i JOIN FETCH i.product p
            WHERE i.quantity > 0
            AND LOWER(p.brand) = LOWER(:brand)
            AND p.isHidden = FALSE
            """)
    Page<Inventory> filterProductByBrand(@Param("brand") String brand, Pageable pageable);

    // Out-of-stock products (quantity is zero) that are not hidden, each with its product joined in
    @Query(value = """
            SELECT i FROM Inventory i JOIN FETCH i.product p
            WHERE i.quantity = 0
            AND p.isHidden = FALSE
            """)
    Page<Inventory> listOutOfStockProducts(Pageable pageable);

    // Hidden products, in or out of stock, each with its product joined in
    @Query(value = """
            SELECT i FROM Inventory i JOIN FETCH i.product p
            WHERE p.isHidden = TRUE
            """)
    Page<Inventory> listHiddenProducts(Pageable pageable);




}
