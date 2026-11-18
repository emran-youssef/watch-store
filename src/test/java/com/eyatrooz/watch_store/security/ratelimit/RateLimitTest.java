package com.eyatrooz.watch_store.security.ratelimit;

import com.eyatrooz.watch_store.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Low limits, so this class gets its own app with its own counters
@TestPropertySource(properties = {
        "app.rate-limit.guest-order.requests=2",
        "app.rate-limit.customer-order.requests=2",
        "app.rate-limit.register.requests=2",
        "app.rate-limit.login.requests=2",
        "app.rate-limit.change-password.requests=2"
})
class RateLimitTest extends IntegrationTest {

    // Counters stay between tests, so each test uses its own IPs, emails and user ids

    @Test
    void guestOrder_thirdFromSameIp_returns429_withRetryAfterAndMessage() throws Exception {
        Long productId = createProduct("Seamaster", "Omega", 10);

        guestOrder("10.0.0.1", productId).andExpect(status().isCreated());
        guestOrder("10.0.0.1", productId).andExpect(status().isCreated());

        // 2 per hour: one token comes back every 30 minutes
        guestOrder("10.0.0.1", productId)
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER))
                .andExpect(jsonPath("$.type").value("TOO_MANY_REQUESTS"))
                .andExpect(jsonPath("$.message").value("Too many attempts. Please try again in 30 minutes."))
                .andExpect(jsonPath("$.fieldErrors").isEmpty())
                .andExpect(jsonPath("$.path").value("/api/guest/orders"));

        // Another IP has its own counter
        guestOrder("10.0.0.2", productId).andExpect(status().isCreated());
    }

    @Test
    void register_thirdFromSameIp_returns429() throws Exception {
        register("10.0.1.1", "a@gmail.com").andExpect(status().isCreated());
        register("10.0.1.1", "b@gmail.com").andExpect(status().isCreated());

        register("10.0.1.1", "c@gmail.com").andExpect(status().isTooManyRequests());

        // Another IP has its own counter
        register("10.0.1.2", "c@gmail.com").andExpect(status().isCreated());
    }

    @Test
    void login_thirdForSameEmail_returns429_evenInOtherCase() throws Exception {
        login("ali@gmail.com").andExpect(status().is(not(429)));
        login("ali@gmail.com").andExpect(status().is(not(429)));

        login("  ALI@gmail.com ").andExpect(status().isTooManyRequests());

        // Another email has its own counter
        login("omar@gmail.com").andExpect(status().is(not(429)));
    }

    @Test
    void customerOrder_thirdForSameAccount_returns429() throws Exception {
        customerOrder(2001L).andExpect(status().is(not(429)));
        customerOrder(2001L).andExpect(status().is(not(429)));

        customerOrder(2001L).andExpect(status().isTooManyRequests());

        // Another account has its own counter
        customerOrder(2002L).andExpect(status().is(not(429)));
    }

    @Test
    void changePassword_thirdForSameAccount_returns429() throws Exception {
        changePassword(3001L).andExpect(status().is(not(429)));
        changePassword(3001L).andExpect(status().is(not(429)));

        changePassword(3001L).andExpect(status().isTooManyRequests());

        // Another account has its own counter
        changePassword(3002L).andExpect(status().is(not(429)));
    }

    // ---------- helpers ----------

    private ResultActions guestOrder(String ip, Long productId) throws Exception {
        return mockMvc.perform(post("/api/guest/orders")
                .header("X-Forwarded-For", ip)
                .header("Idempotency-Key", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "fullName": "Sara Haddad", "email": "sara@gmail.com", "phone": "0791234567",
                          "address": { "city": "Amman", "street": "Rainbow Street" },
                          "items": [ { "productId": %d, "quantity": 1 } ] }
                        """.formatted(productId)));
    }

    private ResultActions register(String ip, String email) throws Exception {
        return mockMvc.perform(post("/api/auth/register")
                .header("X-Forwarded-For", ip)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "email": "%s", "password": "Secret123!", "code": "%s" }
                        """.formatted(email, codeFor(email))));
    }

    private ResultActions login(String email) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "email": "%s", "password": "Secret123!" }
                        """.formatted(email)));
    }

    // The user doesn't need to exist: the limit is checked before the order is placed
    private ResultActions customerOrder(Long userId) throws Exception {
        return mockMvc.perform(post("/api/orders")
                .cookie(loginAs(userId))
                .header("Idempotency-Key", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "newAddress": { "city": "Amman", "street": "Rainbow Street" }, "phone": "0791234567" }
                        """));
    }

    // The user doesn't need to exist: the limit is checked before the password is changed
    private ResultActions changePassword(Long userId) throws Exception {
        return mockMvc.perform(put("/api/auth/password")
                .cookie(loginAs(userId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "currentPassword": "Secret123!", "newPassword": "NewSecret456!" }
                        """));
    }
}
