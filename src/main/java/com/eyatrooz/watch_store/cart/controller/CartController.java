package com.eyatrooz.watch_store.cart.controller;

import com.eyatrooz.watch_store.cart.dto.AddCartItemRequest;
import com.eyatrooz.watch_store.cart.dto.CartResponse;
import com.eyatrooz.watch_store.cart.dto.UpdateCartItemRequest;
import com.eyatrooz.watch_store.cart.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    @GetMapping
    public ResponseEntity<CartResponse> get(@AuthenticationPrincipal Jwt jwt){
        // The token's subject is the logged-in user's id (set in TokenService.createToken)
        Long userId = Long.valueOf(jwt.getSubject());
        return ResponseEntity.ok(cartService.getCart(userId));
    }

    @PostMapping("/items")
    public ResponseEntity<CartResponse> addToCart(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AddCartItemRequest request){
        Long userId = Long.valueOf(jwt.getSubject());
        return ResponseEntity.ok(cartService.addToCart(userId, request));
    }

    @PutMapping("/items/{itemId}")
    public ResponseEntity<CartResponse> updateCartItem(
            @PathVariable Long itemId, @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateCartItemRequest request){
        Long userId = Long.valueOf(jwt.getSubject());
        return ResponseEntity.ok(cartService.updateCartItem(userId, itemId, request));
    }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<CartResponse> removeCartItem(@PathVariable Long itemId, @AuthenticationPrincipal Jwt jwt){
        Long userId = Long.valueOf(jwt.getSubject());
        return ResponseEntity.ok(cartService.removeCartItem(userId, itemId));
    }
}
