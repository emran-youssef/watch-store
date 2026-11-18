package com.eyatrooz.watch_store.user.controller.auth;

import com.eyatrooz.watch_store.security.ratelimit.ClientIp;
import com.eyatrooz.watch_store.security.ratelimit.RateLimitProperties;
import com.eyatrooz.watch_store.security.ratelimit.RateLimiter;
import com.eyatrooz.watch_store.security.jwt.TokenService;
import com.eyatrooz.watch_store.user.dto.auth.*;
import com.eyatrooz.watch_store.user.service.auth.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final TokenService tokenService;
    private final RateLimiter rateLimiter;
    private final RateLimitProperties limits;

    @PostMapping("/register")
    public ResponseEntity<AuthSession> register(@Valid @RequestBody RegisterRequest request, HttpServletRequest http){
        rateLimiter.check("register:" + ClientIp.from(http), limits.register());
        var result = authService.register(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .header(HttpHeaders.SET_COOKIE, result.accessCookie().toString())
                .header(HttpHeaders.SET_COOKIE, result.refreshCookie().toString())
                .body(result.session());
    }

    @PostMapping("/register/code")
    // Sends a register code to the email; the resend button calls this too
    public ResponseEntity<Void> sendRegisterCode(@Valid @RequestBody RegisterCodeRequest request){
        // Same email in any case or spacing shares one counter
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        rateLimiter.check("register-code:" + email, limits.registerCode());
        authService.sendRegisterCode(request);

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/login")
    public ResponseEntity<AuthSession> login(@Valid @RequestBody LoginRequest request){
        // Same email in any case or spacing shares one counter
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        rateLimiter.check("login:" + email, limits.login());
        var result = authService.login(request);

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, result.accessCookie().toString())
                .header(HttpHeaders.SET_COOKIE, result.refreshCookie().toString())
                .body(result.session());
    }

    @PostMapping("/logout")
    // Turns off this device's refresh token and deletes both cookies
    public ResponseEntity<Void> logout(
            @CookieValue(name = TokenService.REFRESH_COOKIE_NAME, required = false) String refreshToken){
        authService.logout(refreshToken);

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, tokenService.clearCookie().toString())
                .header(HttpHeaders.SET_COOKIE, tokenService.clearRefreshCookie().toString())
                .build();
    }

    @PostMapping("/refresh")
    // Gives a new access cookie from the refresh cookie
    public ResponseEntity<AuthSession> refresh(
            @CookieValue(name = TokenService.REFRESH_COOKIE_NAME, required = false) String refreshToken){
        var result = authService.refresh(refreshToken);

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, result.accessCookie().toString())
                .body(result.session());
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
        rateLimiter.check("change-password:" + userId, limits.changePassword());
        var refreshCookie = authService.changePassword(userId, request);

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                .build();
    }

}
