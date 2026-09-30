package com.eyatrooz.watch_store.user.controller.auth;

import com.eyatrooz.watch_store.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthControllerTest extends IntegrationTest {

    private static final String REGISTER_BODY = """
            { "email": "sara@example.com", "password": "Secret123!" }
            """;

    // ---------- register ----------

    @Test
    void register_createsCustomer() throws Exception {
        register(REGISTER_BODY)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value("sara@example.com"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    @Test
    void register_doesNotCreateProfile() throws Exception {
        Long userId = registerUser("sara@example.com");

        mockMvc.perform(get("/api/profile").param("userId", userId.toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("NOT_FOUND"));
    }

    @Test
    void register_normalisesEmail() throws Exception {
        register("""
                { "email": "  Sara@Example.COM ", "password": "Secret123!" }
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("sara@example.com"));
    }

    @Test
    void register_roleInBody_isIgnored() throws Exception {
        register("""
                { "email": "sara@example.com", "password": "Secret123!", "role": "OWNER" }
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    @Test
    void register_duplicateEmail_returns409() throws Exception {
        register(REGISTER_BODY).andExpect(status().isCreated());

        register(REGISTER_BODY)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("DUPLICATE_ACCOUNT"));
    }

    @Test
    void register_duplicateEmailDifferentCase_returns409() throws Exception {
        register(REGISTER_BODY).andExpect(status().isCreated());

        register("""
                { "email": "SARA@example.com", "password": "Secret123!" }
                """)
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
                { "email": "not-an-email", "password": "Secret123!" }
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
                    { "email": "sara@example.com", "password": "%s" }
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
        Long userId = registerUser("sara@example.com");

        login("""
                { "email": " SARA@example.com", "password": "Secret123!" }
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId))
                .andExpect(jsonPath("$.email").value("sara@example.com"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    @Test
    void login_wrongPassword_returns401() throws Exception {
        registerUser("sara@example.com");

        login("""
                { "email": "sara@example.com", "password": "Wrong123!" }
                """)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.type").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void login_unknownEmail_returnsSame401() throws Exception {
        login("""
                { "email": "nobody@example.com", "password": "Secret123!" }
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

    private ResultActions register(String body) throws Exception {
        return mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions login(String body) throws Exception {
        return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
