package com.eyatrooz.watch_store.product.dto.product;

import com.eyatrooz.watch_store.product.entity.Product;
import com.eyatrooz.watch_store.product.enums.Gender;
import com.eyatrooz.watch_store.product.enums.Movement;

import java.math.BigDecimal;

public record ProductSummary(
        Long id, String name, String brand,
        BigDecimal price, Gender gender, Movement movement,
        String color, BigDecimal caseSize, int availableQuantity, String thumbnailUrl, boolean signature) {

    // Without a thumbnail (null), e.g. a product that has no images
    public static ProductSummary from(Product product, int availableQuantity){
        return from(product, availableQuantity, null);
    }

    public static ProductSummary from(Product product, int availableQuantity, String thumbnailUrl){
        return new ProductSummary(
                product.getId(), product.getName(), product.getBrand(), product.getPrice(),product.getGender(),
                product.getMovement(), product.getColor(), product.getCaseSize(), availableQuantity, thumbnailUrl,
                product.isSignature());
    }
}
