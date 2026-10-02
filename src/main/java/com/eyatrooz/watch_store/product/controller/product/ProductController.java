package com.eyatrooz.watch_store.product.controller.product;

import com.eyatrooz.watch_store.common.dto.PageResponse;
import com.eyatrooz.watch_store.product.dto.product.ProductSummary;
import com.eyatrooz.watch_store.product.service.product.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    @GetMapping
    public ResponseEntity<PageResponse<ProductSummary>> list(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "12") int size){
        return ResponseEntity.ok(productService.listProducts(page, size));
    }

    @GetMapping("/search")
    public ResponseEntity<PageResponse<ProductSummary>> search(
            @RequestParam String q, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "12") int size){
        return ResponseEntity.ok(productService.search(q, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductSummary> get(@PathVariable Long id){
        return ResponseEntity.ok(productService.getProduct(id));
    }

}
