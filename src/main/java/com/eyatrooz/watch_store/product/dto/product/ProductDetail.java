package com.eyatrooz.watch_store.product.dto.product;

import com.eyatrooz.watch_store.product.dto.image.ProductImageResponse;
import com.eyatrooz.watch_store.product.entity.Product;
import com.eyatrooz.watch_store.product.enums.Movement;

import java.math.BigDecimal;
import java.util.List;

// ProductSummary plus all images, oldest first; the first one is the thumbnail (OQ-12)
public record ProductDetail(
        Long id, String name, String brand, BigDecimal price, Movement movement, String color, BigDecimal caseSize,
        int availableQuantity, String thumbnailUrl, List<ProductImageResponse> images) {

    public static ProductDetail from(Product product, int availableQuantity, List<ProductImageResponse> images){
        String thumbnailUrl = images.isEmpty() ? null : images.get(0).imageUrl();

        return new ProductDetail(
                product.getId(), product.getName(), product.getBrand(), product.getPrice(), product.getMovement(),
                product.getColor(), product.getCaseSize(), availableQuantity, thumbnailUrl, images);
    }
}
