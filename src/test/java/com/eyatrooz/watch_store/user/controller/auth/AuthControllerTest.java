package com.eyatrooz.watch_store.user.controller.auth;

import com.eyatrooz.watch_store.support.IntegrationTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthControllerTest extends IntegrationTest {

    private static final String LOGIN_BODY = """
            { "email": "sara@gmail.com", "password": "Secret123!" }
            """;

    // Register body with a new code each time, like after "send code"
    private String registerBody() {
        return """
                { "email": "sara@gmail.com", "password": "Secret123!", "code": "%s" }
                """.formatted(codeFor("sara@gmail.com"));
    }

    // ---------- register ----------

    @Test
    void register_createsCustomer() throws Exception {
        register(registerBody())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.id").isNumber())
                .andExpect(jsonPath("$.user.email").value("sara@gmail.com"))
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"));
    }

    @Test
    void register_doesNotCreateProfile() throws Exception {
        Long userId = registerUser("sara@gmail.com");

        mockMvc.perform(get("/api/profile").cookie(loginAs(userId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("NOT_FOUND"));
    }

    @Test
    void register_normalisesEmail() throws Exception {
        register("""
                { "email": "  Sara@Gmail.COM ", "password": "Secret123!", "code": "%s" }
                """.formatted(codeFor("sara@gmail.com")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.email").value("sara@gmail.com"));
    }

    @Test
    void register_roleInBody_isIgnored() throws Exception {
        register("""
                { "email": "sara@gmail.com", "password": "Secret123!", "role": "OWNER", "code": "%s" }
                """.formatted(codeFor("sara@gmail.com")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"));
    }

    @Test
    void register_duplicateEmail_returns409() throws Exception {
        register(registerBody()).andExpect(status().isCreated());

        register(registerBody())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("DUPLICATE_ACCOUNT"));
    }

    @Test
    void register_duplicateEmailDifferentCase_returns409() throws Exception {
        register(registerBody()).andExpect(status().isCreated());

        register("""
                { "email": "SARA@gmail.com", "password": "Secret123!", "code": "%s" }
                """.formatted(codeFor("sara@gmail.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("DUPLICATE_ACCOUNT"));
    }

    @Test
    void register_missingEmailAndPassword_returnsFieldErrors() throws Exception {
        register("{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("email")))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("password")));
    }

    @Test
    void register_invalidEmail_returns400() throws Exception {
        register("""
                { "email": "not-an-email", "password": "Secret123!", "code": "123456" }
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("email"));
    }

    @Test
    void register_weakPasswords_areRejected() throws Exception {
        // too short, no number, no symbol, no letter, too long (65 chars)
        String[] weak = {"Ab1!", "Secret!!!", "Secret123", "12345678!", "A1!" + "a".repeat(62)};

        for (String password : weak) {
            register("""
                    { "email": "sara@gmail.com", "password": "%s", "code": "123456" }
                    """.formatted(password))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors", hasSize(1)))
                    .andExpect(jsonPath("$.fieldErrors[0].field").value("password"));
        }
    }

    @Test
    void register_malformedJson_returns400() throws Exception {
        register("{ \"email\": ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("VALIDATION_FAILED"));
    }

    @Test
    void validationError_hasErrorResponseShape() throws Exception {
        register("{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.message").isString())
                .andExpect(jsonPath("$.fieldErrors[0].field").isString())
                .andExpect(jsonPath("$.fieldErrors[0].message").isString())
                .andExpect(jsonPath("$.path").value("/api/auth/register"))
                .andExpect(jsonPath("$.timestamp").isString());
    }

    // ---------- login ----------

    @Test
    void login_withCorrectCredentials_returnsUser() throws Exception {
        Long userId = registerUser("sara@gmail.com");

        login("""
                { "email": " SARA@gmail.com", "password": "Secret123!" }
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.id").value(userId))
                .andExpect(jsonPath("$.user.email").value("sara@gmail.com"))
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"));
    }

    @Test
    void login_wrongPassword_returns401() throws Exception {
        registerUser("sara@gmail.com");

        login("""
                { "email": "sara@gmail.com", "password": "Wrong123!" }
                """)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.type").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void login_unknownEmail_returnsSame401() throws Exception {
        login("""
                { "email": "nobody@gmail.com", "password": "Secret123!" }
                """)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.type").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void login_missingFields_returns400() throws Exception {
        login("{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("email")))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("password")));
    }

    // ---------- login cookie ----------

    @Test
    void register_setsTheLoginCookie_andReturnsWhenItEnds() throws Exception {
        register(registerBody())
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("access_token=")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Secure")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("SameSite=Lax")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Path=/")))
                .andExpect(jsonPath("$.expiresAt").isString());
    }

    @Test
    void register_bodyNeverHoldsTheToken() throws Exception {
        register(registerBody())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cookie").doesNotExist())
                .andExpect(jsonPath("$.token").doesNotExist());
    }

    @Test
    void login_cookieWorksOnTheNextRequest() throws Exception {
        Long userId = registerUser("sara@gmail.com");

        String setCookie = login(LOGIN_BODY)
                .andExpect(status().isOk())
                .andReturn().getResponse().getHeader(HttpHeaders.SET_COOKIE);

        mockMvc.perform(get("/api/auth/me").cookie(cookieFrom(setCookie)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.id").value(userId));
    }

    @Test
    void login_wrongPassword_setsNoCookie() throws Exception {
        registerUser("sara@gmail.com");

        login("""
                { "email": "sara@gmail.com", "password": "Wrong123!" }
                """)
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
    }

    @Test
    void passwords_areStoredAsBcryptHashes() throws Exception {
        Long userId = registerUser("sara@gmail.com");

        String stored = jdbcTemplate.queryForObject("SELECT password FROM users WHERE id = ?", String.class, userId);

        assertThat(stored).startsWith("$2").isNotEqualTo("Secret123!");
    }

    // ---------- me ----------

    @Test
    void me_returnsTheUserFromTheToken() throws Exception {
        Long userId = registerUser("sara@gmail.com");

        mockMvc.perform(get("/api/auth/me").cookie(loginAs(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.id").value(userId))
                .andExpect(jsonPath("$.user.email").value("user" + userId + "@gmail.com"))
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.expiresAt").isString());
    }

    @Test
    void me_withoutLogin_returns401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.type").value("UNAUTHENTICATED"))
                .andExpect(jsonPath("$.message").value("Please log in to continue"));
    }

    // ---------- logout ----------

    @Test
    void logout_deletesTheCookie() throws Exception {
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isNoContent())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("access_token=;")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")));
    }

    // ---------- change password ----------

    @Test
    void changePassword_usesTheLoggedInUser() throws Exception {
        Long userId = registerUser("sara@gmail.com");

        mockMvc.perform(put("/api/auth/password").cookie(loginAs(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "currentPassword": "Secret123!", "newPassword": "NewSecret456!" }
                                """))
                .andExpect(status().isNoContent());

        login("""
                { "email": "sara@gmail.com", "password": "NewSecret456!" }
                """)
                .andExpect(status().isOk());
    }

    @Test
    void changePassword_withoutLogin_returns401() throws Exception {
        mockMvc.perform(put("/api/auth/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "currentPassword": "Secret123!", "newPassword": "NewSecret456!" }
                                """))
                .andExpect(status().isUnauthorized());
    }

    // ---------- refresh token ----------

    @Test
    void login_setsRefreshCookie_andSavesOnlyItsHash() throws Exception {
        registerUser("sara@gmail.com");

        MvcResult result = login(LOGIN_BODY).andExpect(status().isOk()).andReturn();

        assertThat(setCookieHeader(result, "refresh_token"))
                .contains("HttpOnly", "Secure", "SameSite=Lax", "Path=/api/auth");

        String token = cookieNamed(result, "refresh_token").getValue();
        Integer rows = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM refresh_tokens WHERE token_hash = ?", Integer.class, tokenService.hash(token));

        assertThat(rows).isEqualTo(1);
    }

    @Test
    void refresh_givesANewAccessCookieThatWorks() throws Exception {
        Long userId = registerUser("sara@gmail.com");
        Cookie refreshCookie = cookieNamed(login(LOGIN_BODY).andReturn(), "refresh_token");

        MvcResult result = mockMvc.perform(post("/api/auth/refresh").cookie(refreshCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.id").value(userId))
                .andExpect(jsonPath("$.expiresAt").isString())
                .andReturn();

        mockMvc.perform(get("/api/auth/me").cookie(cookieNamed(result, "access_token")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.id").value(userId));
    }

    @Test
    void refresh_afterLogout_returns401() throws Exception {
        registerUser("sara@gmail.com");
        Cookie refreshCookie = cookieNamed(login(LOGIN_BODY).andReturn(), "refresh_token");

        mockMvc.perform(post("/api/auth/logout").cookie(refreshCookie))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/auth/refresh").cookie(refreshCookie))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.type").value("UNAUTHENTICATED"));
    }

    @Test
    void changePassword_logsOutOtherDevices_andKeepsThisOne() throws Exception {
        Long userId = registerUser("sara@gmail.com");
        Cookie otherDevice = cookieNamed(login(LOGIN_BODY).andReturn(), "refresh_token");

        MvcResult result = mockMvc.perform(put("/api/auth/password").cookie(loginAs(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "currentPassword": "Secret123!", "newPassword": "NewSecret456!" }
                                """))
                .andExpect(status().isNoContent())
                .andReturn();
        Cookie thisDevice = cookieNamed(result, "refresh_token");

        mockMvc.perform(post("/api/auth/refresh").cookie(otherDevice))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/refresh").cookie(thisDevice))
                .andExpect(status().isOk());
    }

    @Test
    void refreshToken_cantBeUsedAsAccessToken() throws Exception {
        registerUser("sara@gmail.com");
        String refreshToken = cookieNamed(login(LOGIN_BODY).andReturn(), "refresh_token").getValue();

        mockMvc.perform(get("/api/auth/me").cookie(new Cookie("access_token", refreshToken)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.type").value("UNAUTHENTICATED"));
    }

    // The Set-Cookie header for the cookie with this name
    private static String setCookieHeader(MvcResult result, String name){
        return result.getResponse().getHeaders(HttpHeaders.SET_COOKIE).stream()
                .filter(header -> header.startsWith(name + "="))
                .findFirst()
                .orElseThrow();
    }

    // The cookie with this name, as the browser would send it back
    private static Cookie cookieNamed(MvcResult result, String name){
        String setCookie = setCookieHeader(result, name);
        String value = setCookie.substring(setCookie.indexOf('=') + 1, setCookie.indexOf(';'));
        return new Cookie(name, value);
    }

    // Turns a Set-Cookie header into the cookie the browser would send back
    private static Cookie cookieFrom(String setCookie){
        String value = setCookie.substring(setCookie.indexOf('=') + 1, setCookie.indexOf(';'));
        return new Cookie("access_token", value);
    }

    private ResultActions register(String body) throws Exception {
        return mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions login(String body) throws Exception {
        return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
