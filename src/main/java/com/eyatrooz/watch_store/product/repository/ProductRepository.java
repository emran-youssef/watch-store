package com.eyatrooz.watch_store.product.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.eyatrooz.watch_store.product.entity.Product;

public interface ProductRepository extends JpaRepository<Product, Long> {

}
