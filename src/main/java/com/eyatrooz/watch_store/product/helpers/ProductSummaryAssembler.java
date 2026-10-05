package com.eyatrooz.watch_store.product.helpers;

import com.eyatrooz.watch_store.common.dto.PageResponse;
import com.eyatrooz.watch_store.product.dto.product.ProductSummary;
import com.eyatrooz.watch_store.product.entity.Inventory;
import com.eyatrooz.watch_store.product.entity.ProductImage;
import com.eyatrooz.watch_store.product.repository.ProductImageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.stream.Collectors;

// Turns a page of inventory rows into the page of product summaries the API returns
@Component
@RequiredArgsConstructor
public class ProductSummaryAssembler {

    private final ProductImageRepository productImageRepository;

    // Builds the page's summaries with each product's thumbnail, loaded in one query for the whole page
    public PageResponse<ProductSummary> toSummaries(Page<Inventory> inventories){
        var productIds = inventories.map(Inventory::getProductId).toList();

        Map<Long, String> thumbnails = productIds.isEmpty() ? Map.of() :
                productImageRepository.findThumbnails(productIds).stream()
                        .collect(Collectors.toMap(image -> image.getProduct().getId(), ProductImage::getImageUrl));

        return PageResponse.from(inventories.map(inventory -> ProductSummary.from(
                inventory.getProduct(), inventory.getQuantity(), thumbnails.get(inventory.getProductId()))));
    }
}
