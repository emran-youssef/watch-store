package com.eyatrooz.watch_store.cart.helpers;

import com.eyatrooz.watch_store.cart.dto.CartItemResponse;
import com.eyatrooz.watch_store.cart.dto.CartResponse;
import com.eyatrooz.watch_store.cart.entity.Cart;
import com.eyatrooz.watch_store.cart.entity.CartItem;
import com.eyatrooz.watch_store.product.dto.product.ProductSummary;
import com.eyatrooz.watch_store.product.helpers.ProductSummaryAssembler;
import com.eyatrooz.watch_store.product.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

// Turns a cart into the cart response
@Component
@RequiredArgsConstructor
public class CartResponseAssembler {

    private final InventoryRepository inventoryRepository;
    private final ProductSummaryAssembler productSummaryAssembler;

    // The whole cart: every cart item with its product, oldest first, and the subtotal
    public CartResponse toResponse(Cart cart){
        var items = cart.getItems().stream().sorted(Comparator.comparing(CartItem::getId)).toList();

        // Every product's summary (current price, stock and thumbnail) by product id
        var productIds = items.stream().map(item -> item.getProduct().getId()).toList();
        Map<Long, ProductSummary> products =
                productSummaryAssembler.toSummaries(inventoryRepository.findAllById(productIds)).stream()
                        .collect(Collectors.toMap(ProductSummary::id, Function.identity()));

        // A cart item is unavailable when the owner has hidden its product
        var itemResponses = items.stream()
                .map(item -> new CartItemResponse(
                        item.getId(), products.get(item.getProduct().getId()), item.getQuantity(),
                        !item.getProduct().isHidden()))
                .toList();

        // Unavailable cart items don't count towards the subtotal
        var subtotal = itemResponses.stream()
                .filter(itemResponse -> itemResponse.available())
                .map(itemResponse -> itemResponse.product().price()
                        .multiply(BigDecimal.valueOf(itemResponse.quantity())))
                .reduce(new BigDecimal("0.00"), BigDecimal::add);

        return new CartResponse(itemResponses, subtotal);
    }
}
