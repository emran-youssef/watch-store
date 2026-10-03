package com.eyatrooz.watch_store.product.dto.image;

import com.eyatrooz.watch_store.product.entity.ProductImage;

public record ProductImageResponse(Long id, String imageUrl) {

    public static ProductImageResponse from(ProductImage image){
        return new ProductImageResponse(image.getId(), image.getImageUrl());
    }
}
