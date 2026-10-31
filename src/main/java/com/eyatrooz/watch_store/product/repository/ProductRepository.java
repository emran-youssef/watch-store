package com.eyatrooz.watch_store.product.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.eyatrooz.watch_store.product.entity.Product;

import java.util.List;
import java.util.Optional;


public interface ProductRepository extends JpaRepository<Product, Long> {

    @Query("""
            SELECT DISTINCT p.brand FROM Product p
            WHERE p.isHidden = FALSE
            ORDER BY p.brand
            """)
    List<String> findDistinctBrands();

    // One product by id, hidden products are skipped
    @Query("SELECT p FROM Product p WHERE p.id = :id AND p.isHidden = FALSE")
    Optional<Product> findAvailableProduct(@Param("id") Long id);

    // One hidden product by id, used to restore it
    @Query("SELECT p FROM Product p WHERE p.id = :id AND p.isHidden = TRUE")
    Optional<Product> findHiddenProduct(@Param("id") Long id);

    @Query("""
            SELECT COUNT(p) FROM Product p 
            WHERE p.isHidden = TRUE
            """)
    // How many products are hidden: for the owner dashboard badges
    Long countHiddenProducts();


}
