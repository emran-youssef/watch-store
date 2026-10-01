package com.eyatrooz.watch_store.user.controller.auth;

import com.eyatrooz.watch_store.user.dto.auth.ChangePasswordRequest;
import com.eyatrooz.watch_store.user.dto.auth.LoginRequest;
import com.eyatrooz.watch_store.user.dto.auth.RegisterRequest;
import com.eyatrooz.watch_store.user.dto.auth.UserSummary;
import com.eyatrooz.watch_store.user.service.auth.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<UserSummary> register(@Valid @RequestBody RegisterRequest request){
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<UserSummary> login(@Valid @RequestBody LoginRequest request){
        return ResponseEntity.ok(authService.login(request));
    }

    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(@RequestParam Long userId, @Valid @RequestBody ChangePasswordRequest request){
        authService.changePassword(userId, request);
        return ResponseEntity.noContent().build();
    }

}
