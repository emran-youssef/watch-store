package com.eyatrooz.watch_store.user.controller.address;

import com.eyatrooz.watch_store.user.dto.address.AddressRequest;
import com.eyatrooz.watch_store.user.dto.address.AddressResponse;
import com.eyatrooz.watch_store.user.dto.address.UpdateAddressRequest;
import com.eyatrooz.watch_store.user.service.address.AddressService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/addresses")
public class AddressController {

    private final AddressService addressService;

    @PostMapping
    public ResponseEntity<AddressResponse> create(
            @RequestParam Long userId, @Valid @RequestBody AddressRequest request){

        return ResponseEntity.status(HttpStatus.CREATED).body(addressService.create(userId, request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<AddressResponse> update(
            @PathVariable Long id, @RequestParam Long userId, @Valid @RequestBody UpdateAddressRequest request){

        return ResponseEntity.ok(addressService.update(userId, id, request));
    }
}
