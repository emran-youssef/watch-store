package com.eyatrooz.watch_store.product.controller.inventory;

import com.eyatrooz.watch_store.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdminInventoryControllerTest extends IntegrationTest {

    // ---------- set quantity ----------

    @Test
    void setQuantity_returns200WithNewQuantity() throws Exception {
        Long productId = createProduct("Seamaster 300", "Omega", 5);

        setQuantity(productId, """
                { "quantity": 12 }
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(productId))
                .andExpect(jsonPath("$.name").value("Seamaster 300"))
                .andExpect(jsonPath("$.availableQuantity").value(12));

        mockMvc.perform(get("/api/products/{id}", productId))
                .andExpect(jsonPath("$.availableQuantity").value(12));
    }

    private ResultActions setQuantity(Long productId, String body) throws Exception {
        return mockMvc.perform(put("/api/admin/products/{id}/inventory", productId).cookie(ownerCookie())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
