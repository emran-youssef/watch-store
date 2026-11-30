package com.eyatrooz.watch_store.product.dto.product;

import com.eyatrooz.watch_store.product.dto.image.ProductImageResponse;
import com.eyatrooz.watch_store.product.entity.Product;
import com.eyatrooz.watch_store.product.enums.Gender;
import com.eyatrooz.watch_store.product.enums.Movement;

import java.math.BigDecimal;
import java.util.List;

public record ProductDetail(
        Long id, String name, String brand, BigDecimal price, Gender gender, Movement movement, String color, BigDecimal caseSize,
        int availableQuantity, String thumbnailUrl, String details, List<ProductImageResponse> images) {

    public static ProductDetail from(Product product, int availableQuantity, List<ProductImageResponse> images){
        String thumbnailUrl = images.isEmpty() ? null : images.get(0).imageUrl();

        return new ProductDetail(
                product.getId(), product.getName(), product.getBrand(), product.getPrice(), product.getGender(),
                product.getMovement(), product.getColor(), product.getCaseSize(), availableQuantity, thumbnailUrl,
                product.getDetails(), images);
    }
}
