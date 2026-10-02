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

    // Loads the inventory row and its product in one query (a join), instead of two lookups
    @EntityGraph(attributePaths = "product")
    Optional<Inventory> findWithProductByProductId(Long productId);

    // One page of inventory rows, each with its product joined in: no extra query per product
    @EntityGraph(attributePaths = "product")
    Page<Inventory> findAllWithProductBy(Pageable pageable);

    // Products whose name or brand contains the text, ignoring case, each with its product joined in
    @Query(value = """
            select i from Inventory i join fetch i.product p
            where lower(p.name) like lower(concat('%', :text, '%'))
               or lower(p.brand) like lower(concat('%', :text, '%'))
            """,
            countQuery = """
            select count(i) from Inventory i join i.product p
            where lower(p.name) like lower(concat('%', :text, '%'))
               or lower(p.brand) like lower(concat('%', :text, '%'))
            """)
    Page<Inventory> searchWithProduct(@Param("text") String text, Pageable pageable);
}
