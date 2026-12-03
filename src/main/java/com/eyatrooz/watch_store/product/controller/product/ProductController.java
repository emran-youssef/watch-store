package com.eyatrooz.watch_store.product.controller.product;

import com.eyatrooz.watch_store.common.dto.PageResponse;
import com.eyatrooz.watch_store.product.dto.product.ProductDetail;
import com.eyatrooz.watch_store.product.dto.product.ProductSummary;
import com.eyatrooz.watch_store.product.enums.Gender;
import com.eyatrooz.watch_store.product.enums.Movement;
import com.eyatrooz.watch_store.product.enums.ProductSort;
import com.eyatrooz.watch_store.product.service.product.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    @GetMapping("/{id}")
    public ResponseEntity<ProductDetail> getProduct(@PathVariable Long id){
        return ResponseEntity.ok(productService.getProduct(id));
    }

    @GetMapping
    public ResponseEntity<PageResponse<ProductSummary>> listProducts(
            @RequestParam(required = false) String searchText,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) Gender gender,
            @RequestParam(required = false) Movement movement,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) ProductSort sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "21") int size)
    {
        return ResponseEntity.ok(productService.listAvailableProducts(
                searchText, brand, gender, movement, minPrice, maxPrice, sort, page, size));
    }

    @GetMapping("/featured")
    public ResponseEntity<List<ProductSummary>> featured(){
        return ResponseEntity.ok(productService.listFeaturedProducts());
    }

    @GetMapping("/brands")
    public ResponseEntity<List<String>> brands(){
        return ResponseEntity.ok(productService.listBrands());
    }

    @GetMapping("/search")
    public ResponseEntity<PageResponse<ProductSummary>> search(
            @RequestParam String searchText,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "21") int size)
    {
        return ResponseEntity.ok(productService.search(searchText, page, size));
    }

    @GetMapping("/best-sellers")
    public ResponseEntity<List<ProductSummary>> bestSellers(){
        return ResponseEntity.ok(productService.listBestSellingProducts());
    }

    @GetMapping("/signature")
    public ResponseEntity<List<ProductSummary>> listSignature(){
        return ResponseEntity.ok(productService.listSignatureProducts());
    }

}
