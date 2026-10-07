package com.eyatrooz.watch_store.cart.service;

import com.eyatrooz.watch_store.cart.dto.AddCartItemRequest;
import com.eyatrooz.watch_store.cart.dto.CartResponse;
import com.eyatrooz.watch_store.cart.dto.UpdateCartItemRequest;
import com.eyatrooz.watch_store.cart.entity.Cart;
import com.eyatrooz.watch_store.cart.entity.CartItem;
import com.eyatrooz.watch_store.cart.helpers.CartHelper;
import com.eyatrooz.watch_store.cart.helpers.CartResponseAssembler;
import com.eyatrooz.watch_store.cart.repository.CartItemRepository;
import com.eyatrooz.watch_store.cart.repository.CartRepository;
import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.error.exception.ApiException;
import com.eyatrooz.watch_store.product.repository.InventoryRepository;
import com.eyatrooz.watch_store.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CartService {

    private final CartHelper cartHelper;
    private final UserRepository userRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final InventoryRepository inventoryRepository;
    private final CartResponseAssembler cartResponseAssembler;


    // The customer's cart, created empty the first time they add something
    private Cart findOrCreateCart(Long userId) {
        return cartRepository.findByUserId(userId).orElseGet(() -> {
            var user = userRepository.findById(userId)
                    .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "User not found!"));
            return cartRepository.save(Cart.create(user));
        });
    }

    @Transactional
    public CartResponse addToCart(Long userId, AddCartItemRequest request){

        // fetches the inventory with the product
        var inventory = inventoryRepository.findAvailableInventory(request.productId())
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Product not found"));

        var product = inventory.getProduct();
        int stock = inventory.getQuantity();

        var cart = findOrCreateCart(userId);

        // This product's cart item, if it's already in the cart
        var existingItem = cart.getItems().stream()
                .filter(item -> item.getProduct().getId().equals(request.productId()))
                .findFirst();

        int quantityAlreadyInCart = existingItem.map(CartItem::getQuantity).orElse(0);
        int newQuantity = request.quantity() + quantityAlreadyInCart;

        // The total in the cart, not just this request, must fit in stock
        if (newQuantity > stock)
            throw new ApiException(ErrorType.OUT_OF_STOCK, cartHelper.stockMessage(stock, quantityAlreadyInCart));

        // Already in the cart: raise its quantity; otherwise add a new cart item
        if (existingItem.isPresent()) {
            existingItem.get().setQuantity(newQuantity);
        } else {
            cart.addCartItem(cartItemRepository.save(CartItem.create(cart, product, newQuantity)));
        }

        log.info("------ Cart item added: userId={}, productId={}, quantity={} ------",
                userId, product.getId(), newQuantity);

        return cartResponseAssembler.toResponse(cart);
    }

    // The customer's cart; an empty one when they haven't added anything yet
    @Transactional(readOnly = true)
    public CartResponse getCart(Long userId){
        return cartRepository.findByUserId(userId)
                .map(cartResponseAssembler::toResponse)
                .orElseGet(()-> new CartResponse(List.of(), new BigDecimal("0.00")));
    }

    @Transactional
    public CartResponse updateCartItem(Long userId, Long itemId, UpdateCartItemRequest request){

        var cart = cartRepository.findByUserId(userId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this item in your cart"));

        // Only a cart item in the customer's own cart can be changed
        var cartItem = cart.getItems().stream()
                .filter(item -> item.getId().equals(itemId))
                .findFirst()
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this item in your cart"));

        var product = cartItem.getProduct();

        // A product the owner has hidden can only be removed from the cart
        if (product.isHidden())
            throw new ApiException(ErrorType.NOT_FOUND, "This product is not available anymore");

        int stock = inventoryRepository.findById(product.getId())
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Product not found"))
                .getQuantity();

        // The new quantity replaces the old one, so nothing already in the cart is counted
        if (request.quantity() > stock)
            throw new ApiException(ErrorType.OUT_OF_STOCK, cartHelper.stockMessage(stock, 0));

        cartItem.setQuantity(request.quantity());

        log.info("------ Cart item updated: userId={}, productId={}, quantity={} ------",
                userId, product.getId(), request.quantity());

        return cartResponseAssembler.toResponse(cart);
    }

    @Transactional
    public CartResponse removeCartItem(Long userId, Long itemId){

        var cart = cartRepository.findByUserId(userId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this item in your cart"));

        // Only a cart item in the customer's own cart can be removed
        var cartItem = cart.getItems().stream()
                .filter(item -> item.getId().equals(itemId))
                .findFirst()
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this item in your cart"));

        cartItemRepository.delete(cartItem);
        cart.removeCartItem(cartItem);

        log.info("------ Cart item removed: userId={}, itemId={} ------", userId, itemId);

        return cartResponseAssembler.toResponse(cart);
    }


}
