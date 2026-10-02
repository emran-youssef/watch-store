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
        var products = inventoryRepository.findAllWithProductBy(PageRequest.of(page, size, Sort.by("productId")))
                .map(inventory -> ProductSummary.from(inventory.getProduct(), inventory.getQuantity()));

        log.info("------ Products listed: page={}, size={}, count={} ------", page, size, products.getNumberOfElements());

        return PageResponse.from(products);
    }

}
