package com.eyatrooz.watch_store.product.repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import com.eyatrooz.watch_store.product.enums.Gender;
import com.eyatrooz.watch_store.product.enums.Movement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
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

    // The customer's product list: in-stock products, optionally filtered by text in name or brand, brand, gender, movement and/or price range
    // (null = no filter; min price is included, max price is not), sorted by price ('PRICE_DESC' or 'PRICE_ASC') or newest first by default.
    // Each with its product joined in
    @Query(value = """
            SELECT i FROM Inventory i JOIN FETCH i.product p
            WHERE i.quantity > 0
            AND p.isHidden = FALSE
            AND (:text IS NULL
                 OR LOWER(p.name) LIKE LOWER(CONCAT('%', :text, '%'))
                 OR LOWER(p.brand) LIKE LOWER(CONCAT('%', :text, '%')))
            AND (:brand IS NULL OR LOWER(p.brand) = LOWER(:brand))
            AND (:gender IS NULL OR p.gender = :gender)
            AND (:movement IS NULL OR p.movement = :movement)
            AND (:minPrice IS NULL OR p.price >= :minPrice)
            AND (:maxPrice IS NULL OR p.price < :maxPrice)
            ORDER BY
                CASE WHEN :sort = 'PRICE_DESC' THEN p.price END DESC,
                CASE WHEN :sort = 'PRICE_ASC' THEN p.price END ASC,
                p.id DESC
            """)
    Page<Inventory> listAvailableProducts(
            @Param("text") String text,
            @Param("brand") String brand, @Param("gender") Gender gender, @Param("movement") Movement movement,
            @Param("minPrice") BigDecimal minPrice, @Param("maxPrice") BigDecimal maxPrice,
            @Param("sort") String sort, Pageable pageable);

    // The 6 most expensive in-stock products (same price: newest first), each with its product joined in
    @Query("""
            SELECT i FROM Inventory i JOIN FETCH i.product p
            WHERE i.quantity > 0
            AND p.isHidden = FALSE
            ORDER BY p.price DESC, p.id DESC
            LIMIT 6
            """)
    List<Inventory> listMostExpensiveProducts();

    // In-stock products whose name or brand contains the text and that match the gender, each with its product joined in

    @Query("""
            SELECT i FROM Inventory i JOIN FETCH i.product p
            WHERE i.quantity > 0 AND p.isHidden = FALSE
                 AND (:text IS NULL
                 OR LOWER(p.name) LIKE LOWER(CONCAT('%', :text, '%'))
                 OR LOWER(p.brand) LIKE LOWER(CONCAT('%', :text, '%'))
                 OR LOWER(CONCAT(p.brand, ' ', p.name)) LIKE LOWER(CONCAT('%', :text, '%')))
                 AND (:gender IS NULL OR p.gender = :gender)
            """)
    Page<Inventory> search(
            @Param("text") String text, @Param("gender") Gender gender, Pageable pageable);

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
    @Modifying
    @Query("""
            UPDATE Inventory i
            SET i.quantity = i.quantity - :quantity
            WHERE i.product.id = :productId
            AND i.quantity >= :quantity
            """)
    // Used when placing an order, so two customers can't both buy the last unit
    int decreaseStock(@Param("productId") Long productId, @Param("quantity") int quantity);

    @Modifying
    @Query("""
            UPDATE Inventory i
            SET i.quantity = i.quantity + :quantity
            WHERE i.product.id = :productId
            """)
    // Used when an order is cancelled, to give its stock back
    int increaseStock(@Param("productId") Long productId, @Param("quantity") int quantity);

    @Query("""
            SELECT COUNT(i) FROM Inventory i
            JOIN i.product p
            WHERE i.quantity > 0 AND p.isHidden = FALSE 
            """)
    // How many products are in stock and not hidden: for the owner dashboard badges
    Long countInStockProducts();

    @Query("""
            SELECT COUNT(i) FROM Inventory i
            JOIN i.product p
            WHERE i.quantity = 0 AND p.isHidden = FALSE 
            """)
    // How many products are out of stock and not hidden: for the owner dashboard badges
    Long countOutOfStockProducts();

    @Query("""
            SELECT i FROM Inventory i JOIN FETCH i.product p
            WHERE i.quantity > 0
            AND p.isHidden = FALSE
            AND p.soldCount > 0
            ORDER BY p.soldCount DESC
            LIMIT 6
            """)
        // The 6 best-selling in-stock products, each with its product joined in
    List<Inventory> listBestSellingProducts();

    // Signature pieces the owner picked, hidden products are skipped
    @Query("""
          SELECT i FROM Inventory i JOIN FETCH i.product p
            WHERE i.quantity > 0
            AND p.isHidden = FALSE
            AND p.signature = TRUE
            ORDER BY p.id DESC
        
            """)
    List<Inventory> listSignatureProducts();

    @Query("""
            SELECT i FROM Inventory i JOIN FETCH i.product p
            WHERE p.signature = TRUE
            AND p.isHidden = FALSE
            """)
    // Owner list of signature pieces, in or out of stock, hidden products are skipped
    Page<Inventory> listAllSignatureProducts(Pageable pageable);

}
