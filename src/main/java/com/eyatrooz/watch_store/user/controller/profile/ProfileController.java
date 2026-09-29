package com.eyatrooz.watch_store.user.controller.profile;

import com.eyatrooz.watch_store.user.dto.profile.ProfileRequest;
import com.eyatrooz.watch_store.user.dto.profile.ProfileResponse;
import com.eyatrooz.watch_store.user.service.profile.ProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profileService;

    @PostMapping
    public ResponseEntity<ProfileResponse> create(
            @RequestParam Long userId,  @Valid @RequestBody ProfileRequest request){

        return ResponseEntity.status(HttpStatus.CREATED).body(profileService.create(userId, request));
    }
}
