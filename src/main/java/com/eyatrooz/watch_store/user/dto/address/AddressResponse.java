package com.eyatrooz.watch_store.user.dto.address;

import com.eyatrooz.watch_store.user.entity.Address;

public record AddressResponse(Long id, String city, String street, String buildingNumber, String notes) {

    public static AddressResponse from(Address address){
        return new AddressResponse(
                address.getId(), address.getCity(), address.getStreet(), address.getBuildingNumber(), address.getNotes());
    }
}
