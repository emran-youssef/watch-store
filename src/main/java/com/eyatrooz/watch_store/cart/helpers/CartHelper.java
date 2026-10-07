package com.eyatrooz.watch_store.cart.helpers;

import org.springframework.stereotype.Component;

// The small steps the cart service leans on
@Component
public class CartHelper {

    // Why the quantity can't be added, counting what the customer already has in the cart
    public String stockMessage(int stock, int quantityAlreadyInCart) {
        if (stock == 0)
            return "This product is out of stock";
        if (quantityAlreadyInCart == 0)
            return "Only " + stock + " left in stock";
        return "Only " + stock + " left in stock, and you already have " + quantityAlreadyInCart + " in your cart";
    }
}
