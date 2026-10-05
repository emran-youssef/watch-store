package com.eyatrooz.watch_store.product.service.product;

import com.eyatrooz.watch_store.common.dto.PageResponse;
import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.error.exception.ApiException;
import com.eyatrooz.watch_store.product.dto.image.ProductImageResponse;
import com.eyatrooz.watch_store.product.dto.product.ProductDetail;
import com.eyatrooz.watch_store.product.dto.product.ProductSummary;
import com.eyatrooz.watch_store.product.helpers.PageRequests;
import com.eyatrooz.watch_store.product.helpers.ProductSummaryAssembler;
import com.eyatrooz.watch_store.product.repository.InventoryRepository;
import com.eyatrooz.watch_store.product.repository.ProductImageRepository;
import com.eyatrooz.watch_store.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    // Product lists are ordered oldest first, by product id
    private static final Sort OLDEST_FIRST = Sort.by("productId");

    private final InventoryRepository inventoryRepository;
    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;
    private final ProductSummaryAssembler productSummaryAssembler;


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
        var inventories = inventoryRepository.listAvailableProducts(PageRequests.of(page, size, OLDEST_FIRST));

        log.info("------ Products listed: page={}, size={}, count={} ------", page, size, inventories.getNumberOfElements());

        return productSummaryAssembler.toSummaries(inventories);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductSummary> listOutOfStockProducts(int page, int size){
        var inventories = inventoryRepository.listOutOfStockProducts(PageRequests.of(page, size, OLDEST_FIRST));

        log.info("------ Out-of-stock products listed: page={}, size={}, count={} ------", page, size, inventories.getNumberOfElements());

        return productSummaryAssembler.toSummaries(inventories);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductSummary> listProductsByBrand(String brand, int page, int size){

        var inventories = inventoryRepository.filterProductByBrand(brand.trim(), PageRequests.of(page, size, OLDEST_FIRST));

        log.info("------ Products listed by brand: brand={}, page={}, size={}, count={} ------",
                brand.trim(), page, size, inventories.getNumberOfElements());

        return productSummaryAssembler.toSummaries(inventories);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductSummary> search(String text, int page, int size){
        var inventories = inventoryRepository.searchProduct(text.trim(), PageRequests.of(page, size, OLDEST_FIRST));

        log.info("------ Products searched: searchText={}, page={}, size={}, count={} ------",
                text.trim(), page, size, inventories.getNumberOfElements());

        return productSummaryAssembler.toSummaries(inventories);
    }

    @Transactional(readOnly = true)
    public List<String> listBrands(){
        var brands = productRepository.findDistinctBrands();
        log.info("------ Brands listed: count={} ------", brands.size());

        return brands;
    }

}
