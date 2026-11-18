package com.eyatrooz.watch_store.security;

import com.eyatrooz.watch_store.security.jwt.TokenService;
import com.eyatrooz.watch_store.support.IntegrationTest;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SecurityTest extends IntegrationTest {

    @Autowired
    private JwtEncoder jwtEncoder;

    // ---------- not logged in ----------

    @Test
    void protectedEndpoint_withoutCookie_returns401_inOurErrorShape() throws Exception {
        mockMvc.perform(get("/api/cart"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.type").value("UNAUTHENTICATED"))
                .andExpect(jsonPath("$.message").value("Please log in to continue"))
                .andExpect(jsonPath("$.path").value("/api/cart"))
                .andExpect(jsonPath("$.timestamp").isString());
    }

    @Test
    void everyCustomerArea_withoutCookie_returns401() throws Exception {
        String[] paths = {"/api/profile", "/api/addresses", "/api/cart", "/api/orders", "/api/auth/me"};

        for (String path : paths)
            mockMvc.perform(get(path)).andExpect(status().isUnauthorized());
    }

    @Test
    void adminEndpoint_withoutCookie_returns401() throws Exception {
        mockMvc.perform(get("/api/admin/products/hidden"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- bad tokens ----------

    @Test
    void changedToken_returns401() throws Exception {
        String token = loginAs(1L).getValue();
        // Change one letter of the data part, so the signature no longer matches
        int dataStart = token.indexOf('.') + 1;
        char changed = token.charAt(dataStart) == 'a' ? 'b' : 'a';
        String tampered = token.substring(0, dataStart) + changed + token.substring(dataStart + 1);

        mockMvc.perform(get("/api/cart").cookie(new Cookie(TokenService.COOKIE_NAME, tampered)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.type").value("UNAUTHENTICATED"));
    }

    @Test
    void expiredToken_returns401() throws Exception {
        Instant hourAgo = Instant.now().minusSeconds(3600);
        String token = sign(jwtEncoder, "1", "CUSTOMER", hourAgo.minusSeconds(3600), hourAgo);

        mockMvc.perform(get("/api/cart").cookie(new Cookie(TokenService.COOKIE_NAME, token)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.type").value("UNAUTHENTICATED"));
    }

    @Test
    void tokenSignedWithAnotherKey_returns401() throws Exception {
        var otherKey = new SecretKeySpec(
                "another-secret-key-that-is-not-ours-123456".getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        var otherEncoder = new NimbusJwtEncoder(new ImmutableSecret<>(otherKey));
        String token = sign(otherEncoder, String.valueOf(OWNER_ID), "OWNER", Instant.now(), Instant.now().plusSeconds(3600));

        mockMvc.perform(get("/api/admin/products/hidden").cookie(new Cookie(TokenService.COOKIE_NAME, token)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void garbageCookie_returns401() throws Exception {
        mockMvc.perform(get("/api/cart").cookie(new Cookie(TokenService.COOKIE_NAME, "not-a-token")))
                .andExpect(status().isUnauthorized());
    }

    // ---------- roles ----------

    @Test
    void customer_onAdminEndpoint_returns403() throws Exception {
        Long userId = registerUser("sara@gmail.com");

        mockMvc.perform(get("/api/admin/products/hidden").cookie(loginAs(userId)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.type").value("FORBIDDEN"))
                .andExpect(jsonPath("$.message").value("You don't have access to this page"))
                .andExpect(jsonPath("$.path").value("/api/admin/products/hidden"));
    }

    @Test
    void customer_onEveryAdminArea_returns403() throws Exception {
        String[] paths = {"/api/admin/products/hidden", "/api/admin/products/out-of-stock", "/api/admin/orders?status=CONFIRMED"};

        for (String path : paths)
            mockMvc.perform(get(path).cookie(loginAs(1L))).andExpect(status().isForbidden());
    }

    @Test
    void owner_onAdminEndpoint_isAllowed() throws Exception {
        mockMvc.perform(get("/api/admin/products/hidden").cookie(ownerCookie()))
                .andExpect(status().isOk());
    }

    // ---------- public ----------

    @Test
    void publicEndpoints_workWithoutLogin() throws Exception {
        mockMvc.perform(get("/api/products")).andExpect(status().isOk());
        mockMvc.perform(get("/api/health")).andExpect(status().isOk());
        // A missing guest order is a 404, not a 401
        mockMvc.perform(get("/api/guest/orders/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    // ---------- CORS ----------

    @Test
    void corsCheck_fromTheFrontend_isAllowedWithCookies() throws Exception {
        mockMvc.perform(options("/api/cart")
                        .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000"))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true"));
    }

    @Test
    void corsCheck_fromAnotherSite_isRejected() throws Exception {
        mockMvc.perform(options("/api/cart")
                        .header(HttpHeaders.ORIGIN, "http://evil.example.com")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    // Makes a token with the given times, for tokens login would never make
    private static String sign(JwtEncoder encoder, String userId, String role, Instant issuedAt, Instant expiresAt){
        var claims = JwtClaimsSet.builder()
                .subject(userId)
                .claim("email", "test@gmail.com")
                .claim("role", role)
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .build();

        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
