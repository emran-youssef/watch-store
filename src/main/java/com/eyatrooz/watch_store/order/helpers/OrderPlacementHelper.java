package com.eyatrooz.watch_store.order.helpers;

import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.error.exception.ApiException;
import com.eyatrooz.watch_store.common.util.TextUtils;
import com.eyatrooz.watch_store.common.idempotency.IdempotencyKeyRepository;
import com.eyatrooz.watch_store.order.entity.Order;
import com.eyatrooz.watch_store.order.entity.OrderItem;
import com.eyatrooz.watch_store.order.dto.request.PlaceOrderRequest;
import com.eyatrooz.watch_store.user.entity.Address;
import com.eyatrooz.watch_store.user.entity.User;
import com.eyatrooz.watch_store.user.repository.AddressRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// The small steps the order services lean on when placing an order
@Component
@RequiredArgsConstructor
public class OrderPlacementHelper {

    private final AddressRepository addressRepository;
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
                TextUtils.trimToNull(newAddress.buildingNumber()),
                TextUtils.trimToNull(newAddress.notes()));
    }
}
