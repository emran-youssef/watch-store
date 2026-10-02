package com.eyatrooz.watch_store.product.service.product;

import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.error.exception.ApiException;
import com.eyatrooz.watch_store.product.dto.product.CreateProductRequest;
import com.eyatrooz.watch_store.product.dto.product.ProductSummary;
import com.eyatrooz.watch_store.product.entity.Inventory;
import com.eyatrooz.watch_store.product.entity.Product;
import com.eyatrooz.watch_store.product.repository.InventoryRepository;
import com.eyatrooz.watch_store.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;


    @Transactional
    public ProductSummary create(CreateProductRequest request){

        var product = Product.create(
                request.name().trim(), request.brand().trim(),
                request.price(), request.movement(),
                request.color().trim(), request.caseSize()
        );

        var savedProduct = productRepository.save(product);
        log.info("------ Product created: id={} ------", savedProduct.getId());

        var savedInventory = inventoryRepository.save(Inventory.create(product, request.initialQuantity()));
        log.info("------ Inventory created: productId={}, quantity={} ------", savedProduct.getId(), savedInventory.getQuantity());

        return ProductSummary.from(product, savedInventory.getQuantity());
    }


    @Transactional(readOnly = true)
    public ProductSummary getProduct(Long productId){
        var inventory = inventoryRepository.findWithProductByProductId(productId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this product"));

        log.info("------ Product fetched: id={} ------", productId);

        return ProductSummary.from(inventory.getProduct(), inventory.getQuantity());
    }



}
