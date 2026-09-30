package com.eyatrooz.watch_store.user.service.address;

import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.error.exception.ApiException;
import com.eyatrooz.watch_store.user.dto.address.AddressRequest;
import com.eyatrooz.watch_store.user.dto.address.AddressResponse;
import com.eyatrooz.watch_store.user.entity.Address;
import com.eyatrooz.watch_store.user.repository.AddressRepository;
import com.eyatrooz.watch_store.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

        return AddressResponse.from(savedAddress);
    }

    // Optional fields: blank is stored as null, never as an empty string
    private static String trimToNull(String value){
        if (value == null || value.isBlank())
            return null;

        return value.trim();
    }
}
