package com.eyatrooz.watch_store.user.service.address;

import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.error.exception.ApiException;
import com.eyatrooz.watch_store.user.dto.address.AddressRequest;
import com.eyatrooz.watch_store.user.dto.address.AddressResponse;
import com.eyatrooz.watch_store.user.dto.address.UpdateAddressRequest;
import com.eyatrooz.watch_store.user.entity.Address;
import com.eyatrooz.watch_store.user.repository.AddressRepository;
import com.eyatrooz.watch_store.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AddressService {

    private final UserRepository userRepository;
    private final AddressRepository addressRepository;

    @Transactional
    public AddressResponse create(Long userId, AddressRequest request){
        var user = userRepository.findById(userId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find your account!"));

        var address = Address.create(
                user,
                request.city().trim(),
                request.street().trim(),
                trimToNull(request.buildingNumber()),
                trimToNull(request.notes()));

        var savedAddress = addressRepository.save(address);

        log.info("------ Address created: id={}, userId={} ------", savedAddress.getId(), userId);

        return AddressResponse.from(savedAddress);
    }


    @Transactional(readOnly = true)
    public List<AddressResponse> listAddresses(Long userId){
        var addresses = addressRepository.findByUser_IdOrderByIdAsc(userId)
                .stream().map(AddressResponse::from).toList();

        log.info("------ Addresses listed: userId={}, count={} ------", userId, addresses.size());

        return addresses;
    }

    @Transactional(readOnly = true)
    public AddressResponse get(Long userId, Long addressId){
        var address = addressRepository.findByIdAndUser_Id(addressId, userId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this address"));

        log.info("------ Address fetched: id={}, userId={} ------", addressId, userId);

        return AddressResponse.from(address);
    }

    @Transactional
    public AddressResponse update(Long userId, Long addressId, UpdateAddressRequest request){

        var address = addressRepository.findByIdAndUser_Id(addressId, userId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this address"));

        if (request.city() != null) address.setCity(request.city().trim());
        if (request.street() != null) address.setStreet(request.street().trim());
        if (request.buildingNumber() != null) address.setBuildingNumber(trimToNull(request.buildingNumber()));
        if (request.notes() != null) address.setNotes(trimToNull(request.notes()));

        log.info("------ Address updated: id={}, userId={} ------", addressId, userId);

        return AddressResponse.from(address);
    }

    @Transactional
    public void delete(Long userId, Long addressId){
        var address = addressRepository.findByIdAndUser_Id(addressId, userId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find this address"));

        addressRepository.delete(address);

        log.info("------ Address deleted: id={}, userId={} ------", addressId, userId);
    }


    // Optional fields: blank is stored as null, never as an empty string
    private static String trimToNull(String value){
        if (value == null || value.isBlank())
            return null;

        return value.trim();
    }

}
