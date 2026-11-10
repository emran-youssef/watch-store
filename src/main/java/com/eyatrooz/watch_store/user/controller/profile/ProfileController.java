package com.eyatrooz.watch_store.user.controller.profile;

import com.eyatrooz.watch_store.user.dto.profile.ProfileRequest;
import com.eyatrooz.watch_store.user.dto.profile.ProfileResponse;
import com.eyatrooz.watch_store.user.dto.profile.UpdateProfileRequest;
import com.eyatrooz.watch_store.user.service.profile.ProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profileService;

    @PostMapping
    public ResponseEntity<ProfileResponse> create(
            @AuthenticationPrincipal Jwt jwt,  @Valid @RequestBody ProfileRequest request){

        // The token's subject is the logged-in user's id (set in TokenService.createToken)
        Long userId = Long.valueOf(jwt.getSubject());
        return ResponseEntity.status(HttpStatus.CREATED).body(profileService.create(userId, request));
    }

    @GetMapping
    public ResponseEntity<ProfileResponse> get(@AuthenticationPrincipal Jwt jwt){
        Long userId = Long.valueOf(jwt.getSubject());
        return ResponseEntity.ok(profileService.get(userId));
    }

    @PatchMapping
    public ResponseEntity<ProfileResponse> update(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateProfileRequest request){

        Long userId = Long.valueOf(jwt.getSubject());
        return ResponseEntity.ok(profileService.update(userId, request));
    }

    // file is optional here so a missing file gets the friendly INVALID_FILE message from ImageValidator
    @PutMapping(value = "/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ProfileResponse> updateImage(
            @AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) MultipartFile file){

        Long userId = Long.valueOf(jwt.getSubject());
        return ResponseEntity.ok(profileService.updateImage(userId, file));
    }
}
