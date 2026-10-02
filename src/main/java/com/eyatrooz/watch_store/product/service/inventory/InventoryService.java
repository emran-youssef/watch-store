package com.eyatrooz.watch_store.product.service.inventory;

import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.error.exception.ApiException;
import com.eyatrooz.watch_store.product.dto.inventory.UpdateInventoryRequest;
import com.eyatrooz.watch_store.product.dto.product.ProductSummary;
import com.eyatrooz.watch_store.product.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryRepository inventoryRepository;

    @Transactional
    public ProductSummary setQuantity(Long productId, UpdateInventoryRequest request){
        var inventory = inventoryRepository.findWithProductByProductId(productId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this product"));

        int oldQuantity = inventory.getQuantity();
        inventory.setQuantity(request.quantity());

        log.info("------ Inventory updated: productId={}, quantity {} -> {} ------", productId, oldQuantity, inventory.getQuantity());

        return ProductSummary.from(inventory.getProduct(), inventory.getQuantity());
    }

}
