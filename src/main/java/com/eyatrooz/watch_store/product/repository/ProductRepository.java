package com.eyatrooz.watch_store.product.repository;

import com.eyatrooz.watch_store.product.entity.Inventory;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.eyatrooz.watch_store.product.entity.Product;

import java.awt.print.Pageable;
import java.util.List;


public interface ProductRepository extends JpaRepository<Product, Long> {

    @Query("SELECT DISTINCT p.brand FROM Product p ORDER BY p.brand")
    List<String> findDistinctBrands();



}
