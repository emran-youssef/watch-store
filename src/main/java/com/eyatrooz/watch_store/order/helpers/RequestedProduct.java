package com.eyatrooz.watch_store.order.helpers;

import com.eyatrooz.watch_store.product.entity.Product;

public record RequestedProduct(Product product, int quantity) {
}
