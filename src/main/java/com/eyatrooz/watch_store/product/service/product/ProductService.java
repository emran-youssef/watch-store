package com.eyatrooz.watch_store.product.service.product;

import com.eyatrooz.watch_store.common.dto.PageResponse;
import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.error.exception.ApiException;
import com.eyatrooz.watch_store.product.dto.product.ProductSummary;
import com.eyatrooz.watch_store.product.repository.InventoryRepository;
import com.eyatrooz.watch_store.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Public catalog, read-only
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private static final int MAX_PAGE_SIZE = 50;

    private final InventoryRepository inventoryRepository;
    private final ProductRepository productRepository;


    @Transactional(readOnly = true)
    public ProductSummary getProduct(Long productId){
        var inventory = inventoryRepository.findWithProductByProductId(productId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this product"));

        log.info("------ Product fetched: id={} ------", productId);

        return ProductSummary.from(inventory.getProduct(), inventory.getQuantity());
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductSummary> listProducts(int page, int size){
        var products = inventoryRepository.findAllWithProductBy(pageRequest(page, size))
                .map(inventory -> ProductSummary.from(inventory.getProduct(), inventory.getQuantity()));

        log.info("------ Products listed: page={}, size={}, count={} ------", page, size, products.getNumberOfElements());

        return PageResponse.from(products);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductSummary> listProductsByBrand(String brand, int page, int size){

        var products = inventoryRepository.findByBrandWithProduct(brand.trim(), pageRequest(page, size))
                .map(inventory -> ProductSummary.from(inventory.getProduct(), inventory.getQuantity()));

        log.info("------ Products listed by brand: brand={}, page={}, size={}, count={} ------",
                brand.trim(), page, size, products.getNumberOfElements());

        return PageResponse.from(products);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductSummary> search(String text, int page, int size){

        var products = inventoryRepository.searchWithProduct(text.trim(), pageRequest(page, size))
                .map(inventory -> ProductSummary.from(inventory.getProduct(), inventory.getQuantity()));

        log.info("------ Products searched: searchText={}, page={}, size={}, count={} ------",
                text.trim(), page, size, products.getNumberOfElements());

        return PageResponse.from(products);
    }

    @Transactional(readOnly = true)
    public List<String> listBrands(){
        var brands = productRepository.findDistinctBrands();
        log.info("------ Brands listed: count={} ------", brands.size());

        return brands;
    }

    private static PageRequest pageRequest(int page, int size){
        if (page < 0)
            throw new ApiException(ErrorType.VALIDATION_FAILED, "Page can't be negative");

        if (size < 1 || size > MAX_PAGE_SIZE)
            throw new ApiException(ErrorType.VALIDATION_FAILED, "Page size must be between 1 and " + MAX_PAGE_SIZE);

        return PageRequest.of(page, size, Sort.by("productId"));
    }

}
