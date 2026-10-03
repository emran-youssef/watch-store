package com.eyatrooz.watch_store.product.controller.product;

import com.eyatrooz.watch_store.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdminProductControllerTest extends IntegrationTest {

    // ---------- create ----------

    @Test
    void create_returns201WithAllFields() throws Exception {
        createProductRequest(productJson("Seamaster 300", "Omega", 5))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Seamaster 300"))
                .andExpect(jsonPath("$.brand").value("Omega"))
                .andExpect(jsonPath("$.price").value("249.00"))
                .andExpect(jsonPath("$.movement").value("QUARTZ"))
                .andExpect(jsonPath("$.color").value("Black"))
                .andExpect(jsonPath("$.caseSize").value("40.0"))
                .andExpect(jsonPath("$.availableQuantity").value(5))
                .andExpect(jsonPath("$.thumbnailUrl", nullValue()));
    }

    // ---------- update ----------

    @Test
    void update_changesFields_keepsQuantity() throws Exception {
        Long productId = createProduct("Seamaster 300", "Omega", 5);

        updateProduct(productId, """
                { "name": "Speedmaster", "brand": "Omega", "price": "5300.00", "movement": "MECHANICAL",
                  "color": "Silver", "caseSize": "42.0" }
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(productId))
                .andExpect(jsonPath("$.name").value("Speedmaster"))
                .andExpect(jsonPath("$.brand").value("Omega"))
                .andExpect(jsonPath("$.price").value("5300.00"))
                .andExpect(jsonPath("$.movement").value("MECHANICAL"))
                .andExpect(jsonPath("$.color").value("Silver"))
                .andExpect(jsonPath("$.caseSize").value("42.0"))
                .andExpect(jsonPath("$.availableQuantity").value(5));
    }

    // ---------- delete ----------

    @Test
    void delete_returns204_andRemovesProductAndInventory() throws Exception {
        Long productId = createProduct("---Seamaster 300---", "Omega", 5);

        mockMvc.perform(delete("/api/admin/products/{id}", productId))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        mockMvc.perform(get("/api/products/{id}", productId))
                .andExpect(status().isNotFound());

        assertThat(countRows("products", "id", productId)).isZero();
        assertThat(countRows("inventory", "product_id", productId)).isZero();
    }

    private ResultActions createProductRequest(String body) throws Exception {
        return mockMvc.perform(post("/api/admin/products")
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions updateProduct(Long productId, String body) throws Exception {
        return mockMvc.perform(put("/api/admin/products/{id}", productId)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private int countRows(String table, String idColumn, Long id){
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM " + table + " WHERE " + idColumn + " = ?", Integer.class, id);
    }
}
