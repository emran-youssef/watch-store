package com.eyatrooz.watch_store.cart.controller;

import com.eyatrooz.watch_store.cart.dto.AddCartItemRequest;
import com.eyatrooz.watch_store.cart.dto.CartResponse;
import com.eyatrooz.watch_store.cart.dto.UpdateCartItemRequest;
import com.eyatrooz.watch_store.cart.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    @GetMapping
    public ResponseEntity<CartResponse> get(@RequestParam Long userId){
        return ResponseEntity.ok(cartService.getCart(userId));
    }

    @PostMapping("/items")
    public ResponseEntity<CartResponse> addToCart(
            @RequestParam Long userId, @Valid @RequestBody AddCartItemRequest request){
        return ResponseEntity.ok(cartService.addToCart(userId, request));
    }

    @PutMapping("/items/{itemId}")
    public ResponseEntity<CartResponse> updateCartItem(
            @PathVariable Long itemId, @RequestParam Long userId, @Valid @RequestBody UpdateCartItemRequest request){
        return ResponseEntity.ok(cartService.updateCartItem(userId, itemId, request));
    }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<CartResponse> removeCartItem(@PathVariable Long itemId, @RequestParam Long userId){
        return ResponseEntity.ok(cartService.removeCartItem(userId, itemId));
    }
}
