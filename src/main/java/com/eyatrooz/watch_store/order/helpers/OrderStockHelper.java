package com.eyatrooz.watch_store.order.helpers;

import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.error.exception.ApiException;
import com.eyatrooz.watch_store.order.entity.OrderItem;
import com.eyatrooz.watch_store.product.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

// Takes stock when an order is placed and gives it back when it is cancelled
@Component
@RequiredArgsConstructor
public class OrderStockHelper {

    private final InventoryRepository inventoryRepository;

    // The stock check and the decrease are one statement per product; 0 means there was not enough.
    // Always in the same product order, so two orders for the same products can't block each other on stock.
    // Every product is tried before rejecting, so one message names all the short ones
    public void decreaseStock(List<RequestedProduct> requestedProducts){
        var sorted = requestedProducts.stream()
                .sorted(Comparator.comparing(requested -> requested.product().getId()))
                .toList();

        List<String> shortProducts = new ArrayList<>();
        for (RequestedProduct requested : sorted) {
            var product = requested.product();
            int decreased = inventoryRepository.decreaseStock(product.getId(), requested.quantity());
            if (decreased == 0)
                shortProducts.add(product.getName());
        }

        if (!shortProducts.isEmpty())
            throw new ApiException(ErrorType.OUT_OF_STOCK, "Not enough stock for " + joinNames(shortProducts));
    }

    // Gives back the stock of every item, in product id order like decreaseStock
    public void increaseStock(Collection<OrderItem> items){
        var sorted = items.stream()
                .sorted(Comparator.comparing(item -> item.getProduct().getId()))
                .toList();

        for (OrderItem item : sorted)
            inventoryRepository.increaseStock(item.getProduct().getId(), item.getQuantity());
    }

    // msg will be like: "Casio", "Casio and Seiko", "Casio, Seiko and Rolex"
    private static String joinNames(List<String> names){
        if (names.size() == 1)
            return names.get(0);

        return String.join(", ", names.subList(0, names.size() - 1)) + " and " + names.get(names.size() - 1);
    }
}
