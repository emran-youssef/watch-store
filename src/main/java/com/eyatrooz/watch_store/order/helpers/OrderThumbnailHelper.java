package com.eyatrooz.watch_store.order.helpers;

import com.eyatrooz.watch_store.order.entity.Order;
import com.eyatrooz.watch_store.product.entity.ProductImage;
import com.eyatrooz.watch_store.product.repository.ProductImageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

// Loads the watch photos shown in the order answers of the owner, customer and guest
@Component
@RequiredArgsConstructor
public class OrderThumbnailHelper {

    private final ProductImageRepository productImageRepository;

    // Each product's first image by product id, in one query; products without images are absent
    public Map<Long, String> thumbnailsOf(List<Order> orders){
        var productIds = orders.stream()
                .flatMap(order -> order.getItems().stream())
                .map(item -> item.getProduct().getId())
                .distinct()
                .toList();

        return productIds.isEmpty() ? Map.of() :
                productImageRepository.findThumbnails(productIds).stream()
                        .collect(Collectors.toMap(image -> image.getProduct().getId(), ProductImage::getImageUrl));
    }
}
