package com.eyatrooz.watch_store.product.controller.inventory;

import com.eyatrooz.watch_store.product.dto.inventory.UpdateInventoryRequest;
import com.eyatrooz.watch_store.product.dto.product.ProductSummary;
import com.eyatrooz.watch_store.product.service.inventory.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/products/{id}/inventory")
public class AdminInventoryController {

    private final InventoryService inventoryService;

    @PutMapping
    public ResponseEntity<ProductSummary> setQuantity(@PathVariable Long id, @Valid @RequestBody UpdateInventoryRequest request){
        return ResponseEntity.ok(inventoryService.setQuantity(id, request));
    }
}
