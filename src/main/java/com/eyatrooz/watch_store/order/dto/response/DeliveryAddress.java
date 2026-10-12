package com.eyatrooz.watch_store.order.dto.response;

import com.eyatrooz.watch_store.order.entity.Order;

// The address as it was copied into the order.
// Used inside OrderDetail and PlacedOrder
public record DeliveryAddress(
        String city, String street, String buildingNumber, String notes
) {

    public static DeliveryAddress from(Order order) {
        return new DeliveryAddress(
                order.getDeliveryCity(), order.getDeliveryStreet(),
                order.getDeliveryBuildingNumber(), order.getDeliveryNotes());
    }
}
