package com.eyatrooz.watch_store.common.security;

import com.eyatrooz.watch_store.user.dto.auth.AuthSession;
import com.eyatrooz.watch_store.user.dto.auth.UserSummary;
import com.eyatrooz.watch_store.user.enums.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

// Makes login tokens and the cookie that carries them
@Service
@RequiredArgsConstructor
public class TokenService {

    private final JwtEncoder jwtEncoder;
    private final JwtProperties jwtProperties;

    // Name of the cookie that holds the login token
    public static final String COOKIE_NAME = "access_token";

    // Name and path of the cookie that holds the refresh token
    public static final String REFRESH_COOKIE_NAME = "refresh_token";
    private static final String REFRESH_COOKIE_PATH = "/api/auth";

    // A signed token and the time it stops working
    public record Token(String value, Instant expiresAt) {
    }

    // Makes a signed token with the user's id, email and role
    public Token createAccessToken(UserSummary user){
        Instant now = Instant.now();
        Instant expiresAt = now.plus(jwtProperties.lifetime());

        var claims = JwtClaimsSet.builder()
                .subject(user.id().toString())
                .claim("email", user.email())
                .claim("role", user.role().name())
                .claim("type", "access")
                .issuedAt(now)
                .expiresAt(expiresAt)
                .build();

        // The encoder uses RS256 by default, so HS256 must be set here
        var header = JwsHeader.with(MacAlgorithm.HS256).build();

        // The encoder from JwtConfig signs the user's data and gives the token text
        String value = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        return new Token(value, expiresAt);
    }

    // Makes a signed refresh token with the user's id, good for 7 days
    public Token createRefreshToken(UserSummary user){
        Instant now = Instant.now();
        Instant expiresAt = now.plus(jwtProperties.refreshLifetime());

        var claims = JwtClaimsSet.builder()
                .subject(user.id().toString())
                .claim("type", "refresh")
                // Random id, so two tokens made in the same second are still different
                .id(UUID.randomUUID().toString())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .build();

        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        String value = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        return new Token(value, expiresAt);
    }

    // The cookie the browser keeps; JavaScript can't read it; JavaScript can't read it
    public ResponseCookie createCookie(Token token){
        return ResponseCookie.from(COOKIE_NAME, token.value())
                .httpOnly(true)
                .secure(true)
                .sameSite("Lax")
                .path("/")
                .maxAge(jwtProperties.lifetime())
                .build();
    }

    // Same cookie with no value and max age 0, so the browser deletes it on logout
    public ResponseCookie clearCookie(){
        return ResponseCookie.from(COOKIE_NAME, "")
                .httpOnly(true)
                .secure(true)
                .sameSite("Lax")
                .path("/")
                .maxAge(0)
                .build();
    }

    // The refresh cookie; the browser sends it only to /api/auth
    public ResponseCookie createRefreshCookie(Token token){
        return ResponseCookie.from(REFRESH_COOKIE_NAME, token.value())
                .httpOnly(true)
                .secure(true)
                .sameSite("Lax")
                .path(REFRESH_COOKIE_PATH)
                .maxAge(jwtProperties.refreshLifetime())
                .build();
    }

    // Same refresh cookie with no value and max age 0, for logout
    public ResponseCookie clearRefreshCookie(){
        return ResponseCookie.from(REFRESH_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(true)
                .sameSite("Lax")
                .path(REFRESH_COOKIE_PATH)
                .maxAge(0)
                .build();
    }

    // SHA-256 for the refresh token as 64 hex characters; saved instead of the token
    public String hash(String token){
        try {
            byte[] bytes = MessageDigest
                    .getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            // Every Java has SHA-256, so this never happens
            throw new IllegalStateException(e);
        }
    }

    // Turns a checked token back into the user and the time it ends
    // Used by the me endpoint, when the frontend reloads and lost who is logged in
    public AuthSession readSession(Jwt jwt){
        var user = new UserSummary(
                Long.valueOf(jwt.getSubject()),
                jwt.getClaimAsString("email"),
                Role.valueOf(jwt.getClaimAsString("role")));

        return new AuthSession(user, jwt.getExpiresAt());
    }
}
