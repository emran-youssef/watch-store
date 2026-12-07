package com.eyatrooz.watch_store.product.controller.product;

import com.eyatrooz.watch_store.common.dto.PageResponse;
import com.eyatrooz.watch_store.product.dto.product.*;
import com.eyatrooz.watch_store.product.service.product.AdminProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/products")
public class AdminProductController {

    private final AdminProductService adminProductService;

    @GetMapping("/out-of-stock")
    public ResponseEntity<PageResponse<ProductSummary>> listOutOfStock(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size)
    {
        return ResponseEntity.ok(adminProductService.listOutOfStockProducts(page, size));
    }

    @GetMapping("/hidden")
    public ResponseEntity<PageResponse<ProductSummary>> listHidden(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size)
    {
        return ResponseEntity.ok(adminProductService.listHiddenProducts(page, size));
    }

    @GetMapping("/counts")
    public ResponseEntity<AdminProductCounts> counts(){
        return ResponseEntity.ok(adminProductService.productCounts());
    }

    @PostMapping
    public ResponseEntity<ProductSummary> create(
            @Valid @RequestBody CreateProductRequest request)
    {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminProductService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductSummary> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateProductRequest request)
    {
        return ResponseEntity.ok(adminProductService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id){
        adminProductService.hideProduct(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/restore")
    public ResponseEntity<ProductSummary> restore(@PathVariable Long id){
        return ResponseEntity.ok(adminProductService.restoreProduct(id));
    }

    @PutMapping("/{id}/mark-signature")
    public ResponseEntity<SignatureResponse> markSignature(@PathVariable Long id){
        return ResponseEntity.ok(adminProductService.markSignature(id));
    }

    @PutMapping("/{id}/unmark-signature")
    public ResponseEntity<SignatureResponse> unmarkSignature(@PathVariable Long id){
        return ResponseEntity.ok(adminProductService.unmarkSignature(id));
    }

    @GetMapping("/signature")
    public ResponseEntity<PageResponse<ProductSummary>> listSignature(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size)
    {
        return ResponseEntity.ok(adminProductService.listSignatureProducts(page, size));
    }
}

