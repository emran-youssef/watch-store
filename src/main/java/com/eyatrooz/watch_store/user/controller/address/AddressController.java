package com.eyatrooz.watch_store.user.controller.address;

import com.eyatrooz.watch_store.user.dto.address.AddressRequest;
import com.eyatrooz.watch_store.user.dto.address.AddressResponse;
import com.eyatrooz.watch_store.user.dto.address.UpdateAddressRequest;
import com.eyatrooz.watch_store.user.service.address.AddressService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/addresses")
public class AddressController {

    private final AddressService addressService;

    @GetMapping
    public ResponseEntity<List<AddressResponse>> list(@AuthenticationPrincipal Jwt jwt){
        // The token's subject is the logged-in user's id (set in TokenService.createToken)
        Long userId = Long.valueOf(jwt.getSubject());
        return ResponseEntity.ok(addressService.listAddresses(userId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AddressResponse> get(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt){
        Long userId = Long.valueOf(jwt.getSubject());
        return ResponseEntity.ok(addressService.get(userId, id));
    }

    @PostMapping
    public ResponseEntity<AddressResponse> create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AddressRequest request){
        Long userId = Long.valueOf(jwt.getSubject());
        return ResponseEntity.status(HttpStatus.CREATED).body(addressService.create(userId, request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<AddressResponse> update(
            @PathVariable Long id, @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateAddressRequest request){
        Long userId = Long.valueOf(jwt.getSubject());
        return ResponseEntity.ok(addressService.update(userId, id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt){
        Long userId = Long.valueOf(jwt.getSubject());
        addressService.delete(userId, id);
        return ResponseEntity.noContent().build();
    }
}
