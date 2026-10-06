package com.eyatrooz.watch_store.product.helpers;

import com.eyatrooz.watch_store.common.dto.PageResponse;
import com.eyatrooz.watch_store.product.dto.product.ProductSummary;
import com.eyatrooz.watch_store.product.entity.Inventory;
import com.eyatrooz.watch_store.product.entity.ProductImage;
import com.eyatrooz.watch_store.product.repository.ProductImageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

// Turns inventory rows (a page or a plain list) into the product summaries the API returns
@Component
@RequiredArgsConstructor
public class ProductSummaryAssembler {

    private final ProductImageRepository productImageRepository;

    // Builds the page's summaries with each product's thumbnail, loaded in one query for the whole page
    public PageResponse<ProductSummary> toSummaries(Page<Inventory> inventories){
        Map<Long, String> thumbnails = thumbnailsOf(inventories.getContent());

        return PageResponse.from(inventories.map(inventory -> toSummary(inventory, thumbnails)));
    }

    // The same for a plain list of inventory rows that has no paging, like the featured products
    public List<ProductSummary> toSummaries(List<Inventory> inventories){
        Map<Long, String> thumbnails = thumbnailsOf(inventories);

        return inventories.stream().map(inventory -> toSummary(inventory, thumbnails)).toList();
    }

    // Each product's thumbnail url by product id, loaded in one query; products without images are absent
    private Map<Long, String> thumbnailsOf(List<Inventory> inventories){
        var productIds = inventories.stream().map(Inventory::getProductId).toList();

        return productIds.isEmpty() ? Map.of() :
                productImageRepository.findThumbnails(productIds).stream()
                        .collect(Collectors.toMap(image -> image.getProduct().getId(), ProductImage::getImageUrl));
    }

    private ProductSummary toSummary(Inventory inventory, Map<Long, String> thumbnails){
        return ProductSummary.from(
                inventory.getProduct(), inventory.getQuantity(), thumbnails.get(inventory.getProductId()));
    }
}
