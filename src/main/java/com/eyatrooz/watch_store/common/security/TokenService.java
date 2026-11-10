package com.eyatrooz.watch_store.common.security;

import com.eyatrooz.watch_store.user.dto.auth.AuthSession;
import com.eyatrooz.watch_store.user.dto.auth.UserSummary;
import com.eyatrooz.watch_store.user.enums.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

// Makes login tokens and the cookie that carries them
@Service
@RequiredArgsConstructor
public class TokenService {

    private final JwtEncoder jwtEncoder;

    // Name of the cookie that holds the login token
    public static final String COOKIE_NAME = "access_token";

    @Value("${app.jwt.lifetime}")
    private Duration lifetime;

    // A signed token and the time it stops working
    public record Token(String value, Instant expiresAt) {
    }

    // Makes a signed token with the user's id, email and role
    public Token createToken(UserSummary user){
        Instant now = Instant.now();
        Instant expiresAt = now.plus(lifetime);

        var claims = JwtClaimsSet.builder()
                .subject(user.id().toString())
                .claim("email", user.email())
                .claim("role", user.role().name())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .build();

        // The encoder uses RS256 by default, so HS256 must be set here
        var header = JwsHeader.with(MacAlgorithm.HS256).build();

        // The encoder from JwtConfig signs the user's data and gives the token text
        String value = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        return new Token(value, expiresAt);
    }

    // The cookie the browser keeps; JavaScript can't read it
    public ResponseCookie createCookie(Token token){
        return ResponseCookie.from(COOKIE_NAME, token.value())
                .httpOnly(true)
                .secure(true)
                .sameSite("Lax")
                .path("/")
                .maxAge(lifetime)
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
