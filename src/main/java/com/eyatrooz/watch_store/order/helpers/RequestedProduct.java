package com.eyatrooz.watch_store.order.helpers;

import com.eyatrooz.watch_store.product.entity.Product;

// One product and how many of it the order asks for, from a customer's cart or a guest's request
public record RequestedProduct(Product product, int quantity) {
}
