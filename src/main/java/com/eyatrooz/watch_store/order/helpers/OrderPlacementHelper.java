package com.eyatrooz.watch_store.order.helpers;

import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.error.exception.ApiException;
import com.eyatrooz.watch_store.common.idempotency.IdempotencyKeyRepository;
import com.eyatrooz.watch_store.order.entity.Order;
import com.eyatrooz.watch_store.order.entity.OrderItem;
import com.eyatrooz.watch_store.order.dto.request.PlaceOrderRequest;
import com.eyatrooz.watch_store.product.repository.InventoryRepository;
import com.eyatrooz.watch_store.user.entity.Address;
import com.eyatrooz.watch_store.user.entity.User;
import com.eyatrooz.watch_store.user.repository.AddressRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// The small steps the order services lean on when placing an order
@Component
@RequiredArgsConstructor
public class OrderPlacementHelper {

    private final AddressRepository addressRepository;
    private final InventoryRepository inventoryRepository;
    private final IdempotencyKeyRepository idempotencyKeyRepository;

    // The order an earlier request with this key already made, if any
    public Optional<Order> findOrderByKey(UUID idempotencyKey){
        return idempotencyKeyRepository.findByIdempotencyKey(idempotencyKey)
                .map(savedKey -> savedKey.getOrder());
    }

    // A product the owner has hidden must be removed before the order can be placed
    public void rejectHiddenProducts(List<RequestedProduct> requestedProducts){
        for (RequestedProduct requested : requestedProducts) {
            var product = requested.product();
            if (product.isHidden())
                throw new ApiException(
                        ErrorType.OUT_OF_STOCK,
                        product.getName() + " is unavailable. Remove it to place the order.");
        }
    }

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

    // msg will be like: "Casio", "Casio and Seiko", "Casio, Seiko and Rolex"
    private static String joinNames(List<String> names){
        if (names.size() == 1)
            return names.get(0);

        return String.join(", ", names.subList(0, names.size() - 1)) + " and " + names.get(names.size() - 1);
    }

    // Each product's current price times its quantity, added up
    public BigDecimal total(List<RequestedProduct> requestedProducts){
        return requestedProducts.stream()
                .map(requested -> requested.product().getPrice().multiply(BigDecimal.valueOf(requested.quantity())))
                .reduce(new BigDecimal("0.00"), (bigDecimal, augend) -> bigDecimal.add(augend));
    }

    public void addItems(Order order, List<RequestedProduct> requestedProducts){
        for (RequestedProduct requested : requestedProducts)
            order.addOrderItem(OrderItem.create(order, requested.product(), requested.quantity()));
    }

    // Customer orders only: the saved address the customer picked, or the new one they entered (not saved here)
    public Address getDeliveryAddress(User user, Long userId, PlaceOrderRequest request){
        if (request.addressId() != null)
            return addressRepository.findByIdAndUser_Id(request.addressId(), userId)
                    .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this address"));

        var newAddress = request.newAddress();
        return Address.create(
                user,
                newAddress.city().trim(),
                newAddress.street().trim(),
                trimToNull(newAddress.buildingNumber()),
                trimToNull(newAddress.notes()));
    }

    // Optional fields: blank is stored as null, never as an empty string
    public String trimToNull(String value){
        if (value == null || value.isBlank())
            return null;

        return value.trim();
    }
}
