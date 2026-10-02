package com.eyatrooz.watch_store.product.dto.product;

import com.eyatrooz.watch_store.product.entity.Product;
import com.eyatrooz.watch_store.product.enums.Movement;

import java.math.BigDecimal;

public record ProductSummary(
        Long id, String name, String brand, BigDecimal price, Movement movement, String color, BigDecimal caseSize,
        int availableQuantity, String thumbnailUrl) {

    // thumbnailUrl stays null until product images exist (Phase 3)
    public static ProductSummary from(Product product, int availableQuantity){
        return new ProductSummary(
                product.getId(), product.getName(), product.getBrand(), product.getPrice(), product.getMovement(),
                product.getColor(), product.getCaseSize(), availableQuantity, null);
    }
}
