package com.eyatrooz.watch_store.common.health;

import com.eyatrooz.watch_store.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class HealthEndpointTest extends IntegrationTest {

    @Test
    void health_returnsUp() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());
    }

    @Test
    void discoveryPage_isDisabled() throws Exception {
        // Logged in, so the answer is about the page and not about the login
        mockMvc.perform(get("/api").cookie(loginAs(1L)))
                .andExpect(status().isNotFound());
    }
}
