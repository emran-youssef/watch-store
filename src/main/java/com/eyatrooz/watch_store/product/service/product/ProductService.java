package com.eyatrooz.watch_store.product.service.product;

import com.eyatrooz.watch_store.common.dto.PageResponse;
import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.error.exception.ApiException;
import com.eyatrooz.watch_store.product.dto.product.ProductSummary;
import com.eyatrooz.watch_store.product.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Public catalog, read-only
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private static final int MAX_PAGE_SIZE = 50;

    private final InventoryRepository inventoryRepository;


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

    // Matches the product name or the brand
    @Transactional(readOnly = true)
    public PageResponse<ProductSummary> search(String q, int page, int size){
        String text = q.trim();

        if (text.isEmpty())
            throw new ApiException(ErrorType.VALIDATION_FAILED, "Please enter something to search for");

        var products = inventoryRepository.searchWithProduct(text, pageRequest(page, size))
                .map(inventory -> ProductSummary.from(inventory.getProduct(), inventory.getQuantity()));

        log.info("------ Products searched: q={}, page={}, size={}, count={} ------", text, page, size, products.getNumberOfElements());

        return PageResponse.from(products);
    }


    // Rejects a bad page or size with a clear 400, and caps how much one call can load
    private static PageRequest pageRequest(int page, int size){
        if (page < 0)
            throw new ApiException(ErrorType.VALIDATION_FAILED, "Page can't be negative");

        if (size < 1 || size > MAX_PAGE_SIZE)
            throw new ApiException(ErrorType.VALIDATION_FAILED, "Page size must be between 1 and " + MAX_PAGE_SIZE);

        return PageRequest.of(page, size, Sort.by("productId"));
    }

}
