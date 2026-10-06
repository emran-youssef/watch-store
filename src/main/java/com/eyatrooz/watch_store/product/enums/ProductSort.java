package com.eyatrooz.watch_store.product.enums;

import org.springframework.data.domain.Sort;

// The orders the customer's product list can be asked for; the list query orders by the chosen value's name
public enum ProductSort {
    NEWEST,
    PRICE_DESC,
    PRICE_ASC;

    // Newest first by product id, for the product lists whose query has no ORDER BY of its own
    public static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "productId");
}
