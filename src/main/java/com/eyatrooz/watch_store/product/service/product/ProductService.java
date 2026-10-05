package com.eyatrooz.watch_store.product.service.product;

import com.eyatrooz.watch_store.common.dto.PageResponse;
import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.error.exception.ApiException;
import com.eyatrooz.watch_store.product.dto.image.ProductImageResponse;
import com.eyatrooz.watch_store.product.dto.product.ProductDetail;
import com.eyatrooz.watch_store.product.dto.product.ProductSummary;
import com.eyatrooz.watch_store.product.entity.Inventory;
import com.eyatrooz.watch_store.product.entity.ProductImage;
import com.eyatrooz.watch_store.product.repository.InventoryRepository;
import com.eyatrooz.watch_store.product.repository.ProductImageRepository;
import com.eyatrooz.watch_store.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private static final int MAX_PAGE_SIZE = 50;

    private final InventoryRepository inventoryRepository;
    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;


    @Transactional(readOnly = true)
    public ProductDetail getProduct(Long productId){
        var inventory = inventoryRepository.findByProductId(productId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this product"));

        var images = productImageRepository.findByProduct_IdOrderByIdAsc(productId).stream()
                .map(ProductImageResponse::from)
                .toList();

        log.info("------ Product fetched: id={}, images={} ------", productId, images.size());

        return ProductDetail.from(inventory.getProduct(), inventory.getQuantity(), images);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductSummary> listAvailableProducts(int page, int size){
        var inventories = inventoryRepository.listAvailableProducts(pageRequest(page, size));

        log.info("------ Products listed: page={}, size={}, count={} ------", page, size, inventories.getNumberOfElements());

        return toSummaries(inventories);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductSummary> listOutOfStockProducts(int page, int size){
        var inventories = inventoryRepository.listOutOfStockProducts(pageRequest(page, size));

        log.info("------ Out-of-stock products listed: page={}, size={}, count={} ------", page, size, inventories.getNumberOfElements());

        return toSummaries(inventories);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductSummary> listProductsByBrand(String brand, int page, int size){

        var inventories = inventoryRepository.filterProductByBrand(brand.trim(), pageRequest(page, size));

        log.info("------ Products listed by brand: brand={}, page={}, size={}, count={} ------",
                brand.trim(), page, size, inventories.getNumberOfElements());

        return toSummaries(inventories);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductSummary> search(String text, int page, int size){
        var inventories = inventoryRepository.searchProduct(text.trim(), pageRequest(page, size));

        log.info("------ Products searched: searchText={}, page={}, size={}, count={} ------",
                text.trim(), page, size, inventories.getNumberOfElements());

        return toSummaries(inventories);
    }

    @Transactional(readOnly = true)
    public List<String> listBrands(){
        var brands = productRepository.findDistinctBrands();
        log.info("------ Brands listed: count={} ------", brands.size());

        return brands;
    }

    // Builds the page's summaries with each product's thumbnail, loaded in one query for the whole page
    private PageResponse<ProductSummary> toSummaries(Page<Inventory> inventories){
        var productIds = inventories.map(Inventory::getProductId).toList();

        Map<Long, String> thumbnails = productIds.isEmpty() ? Map.of() :
                productImageRepository.findThumbnails(productIds).stream()
                        .collect(Collectors.toMap(image -> image.getProduct().getId(), ProductImage::getImageUrl));

        return PageResponse.from(inventories.map(inventory -> ProductSummary.from(
                inventory.getProduct(), inventory.getQuantity(), thumbnails.get(inventory.getProductId()))));
    }

    private static PageRequest pageRequest(int page, int size){
        if (page < 0)
            throw new ApiException(ErrorType.VALIDATION_FAILED, "Page can't be negative");

        if (size < 1 || size > MAX_PAGE_SIZE)
            throw new ApiException(ErrorType.VALIDATION_FAILED, "Page size must be between 1 and " + MAX_PAGE_SIZE);

        return PageRequest.of(page, size, Sort.by("productId"));
    }

}
