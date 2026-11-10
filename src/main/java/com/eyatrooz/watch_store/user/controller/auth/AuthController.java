package com.eyatrooz.watch_store.user.controller.auth;

import com.eyatrooz.watch_store.common.security.TokenService;
import com.eyatrooz.watch_store.user.dto.auth.*;
import com.eyatrooz.watch_store.user.service.auth.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final TokenService tokenService;

    @PostMapping("/register")
    public ResponseEntity<AuthSession> register(@Valid @RequestBody RegisterRequest request){
        var result = authService.register(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .header(HttpHeaders.SET_COOKIE, result.cookie().toString())
                .body(result.session());
    }

    @PostMapping("/login")
    public ResponseEntity<AuthSession> login(@Valid @RequestBody LoginRequest request){
        var result = authService.login(request);

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, result.cookie().toString())
                .body(result.session());
    }

    @PostMapping("/logout")
    // Makes the browser delete the token cookie; public so it works with an expired token too
    public ResponseEntity<Void> logout(){
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, tokenService.clearCookie().toString())
                .build();
    }

    @GetMapping("/me")
    // Who is logged in and until when, read from the token only
    public ResponseEntity<AuthSession> me(@AuthenticationPrincipal Jwt jwt){
        return ResponseEntity.ok(tokenService.readSession(jwt));
    }

    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ChangePasswordRequest request){
        // The token's subject is the logged-in user's id (set in TokenService.createToken)
        Long userId = Long.valueOf(jwt.getSubject());
        authService.changePassword(userId, request);
        return ResponseEntity.noContent().build();
    }

}
