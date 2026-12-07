package com.eyatrooz.watch_store.product.service.product;

import com.eyatrooz.watch_store.common.dto.PageResponse;
import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.error.exception.ApiException;
import com.eyatrooz.watch_store.product.dto.product.*;
import com.eyatrooz.watch_store.product.entity.Inventory;
import com.eyatrooz.watch_store.product.entity.Product;
import com.eyatrooz.watch_store.product.helpers.PageRequests;
import com.eyatrooz.watch_store.product.helpers.ProductSummaryAssembler;
import com.eyatrooz.watch_store.product.repository.InventoryRepository;
import com.eyatrooz.watch_store.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminProductService {

    // Product lists are ordered newest first, by product id
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "productId");

    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final ProductSummaryAssembler productSummaryAssembler;


    @Transactional
    public ProductSummary create(CreateProductRequest request){

        var product = Product.create(
                request.name().trim(),
                request.brand().trim(),
                request.price(),
                request.gender(),
                request.movement(),
                request.color().trim(),
                request.caseSize(),
                trimToNull(request.details())
        );

        var savedProduct = productRepository.save(product);
        log.info("------ Product created: id={} ------", savedProduct.getId());

        var savedInventory = inventoryRepository.save(Inventory.create(product, request.initialQuantity()));
        log.info("------ Inventory created: productId={}, quantity={} ------", savedProduct.getId(), savedInventory.getQuantity());

        return ProductSummary.from(product, savedInventory.getQuantity());
    }

    @Transactional
    public ProductSummary update(Long productId, UpdateProductRequest request){
        var inventory = inventoryRepository.findAvailableInventory(productId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this product"));

        var product = inventory.getProduct();
        product.setName(request.name().trim());
        product.setBrand(request.brand().trim());
        product.setPrice(request.price());
        product.setGender(request.gender());
        product.setMovement(request.movement());
        product.setColor(request.color().trim());
        product.setCaseSize(request.caseSize());
        product.setDetails(trimToNull(request.details()));

        log.info("------ Product updated: id={} ------", productId);

        return ProductSummary.from(product, inventory.getQuantity());
    }


    @Transactional(readOnly = true)
    public PageResponse<ProductSummary> listOutOfStockProducts(int page, int size){
        var inventories = inventoryRepository.listOutOfStockProducts(PageRequests.of(page, size, NEWEST_FIRST));

        log.info("------ Out-of-stock products listed: page={}, size={}, count={} ------",
                page, size, inventories.getNumberOfElements());

        return productSummaryAssembler.toSummaries(inventories);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductSummary> listHiddenProducts(int page, int size){
        var inventories = inventoryRepository.listHiddenProducts(PageRequests.of(page, size, NEWEST_FIRST));

        log.info("------ Hidden products listed: page={}, size={}, count={} ------",
                page, size, inventories.getNumberOfElements());

        return productSummaryAssembler.toSummaries(inventories);
    }

    @Transactional
    public void hideProduct(Long productId){
        var product = productRepository.findAvailableProduct(productId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this product"));

        if(product.isSignature())
            product.removeSignature();

        product.setHidden(true);

        log.info("------ Product hidden: id={} ------", productId);
    }

    @Transactional
    public ProductSummary restoreProduct(Long productId){
        var product = productRepository.findHiddenProduct(productId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this product"));

        product.setHidden(false);

        // The summary also carries the quantity, which lives in the inventory row
        var inventory = inventoryRepository.findById(productId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this product"));

        log.info("------ Product restored: id={} ------", productId);

        return ProductSummary.from(product, inventory.getQuantity());
    }

    @Transactional(readOnly = true)
    // The product count of each tab for the owner dashboard badges
    public AdminProductCounts productCounts(){
        Long hidden = productRepository.countHiddenProducts();
        Long inStock = inventoryRepository.countInStockProducts();
        Long outOfStock = inventoryRepository.countOutOfStockProducts();

        log.info("------ Owner product counts: inStock={}, outOfStock={}, hidden={} ------",
                inStock, outOfStock, hidden);

        return new AdminProductCounts(hidden, inStock, outOfStock);

    }

    @Transactional
    public SignatureResponse markSignature(Long productId){

        var product = productRepository.findAvailableProduct(productId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this product !"));

        product.makeSignature();
        log.info("------ Product marked as signature: id={} ------", productId);

        return new SignatureResponse(product.getId(), product.isSignature());

    }

    @Transactional
    public SignatureResponse unmarkSignature(Long productId){

        var product = productRepository.findAvailableProduct(productId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this product !"));

        product.removeSignature();
        log.info("------ Product unmarked as signature: id={} ------", productId);

        return new SignatureResponse(product.getId(), product.isSignature());

    }

    // Missing or blank text is stored as null
    private static String trimToNull(String text){
        return (text == null || text.isBlank()) ? null : text.trim();
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductSummary> listSignatureProducts(int page, int size){
        var inventories = inventoryRepository.listAllSignatureProducts(PageRequests.of(page, size, NEWEST_FIRST));

        log.info("------ Owner signature products listed: page={}, size={}, count={} ------",
                page, size, inventories.getNumberOfElements());

        return productSummaryAssembler.toSummaries(inventories);
    }

}
