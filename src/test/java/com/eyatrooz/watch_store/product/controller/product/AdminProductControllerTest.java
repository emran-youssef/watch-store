package com.eyatrooz.watch_store.product.controller.product;

import com.eyatrooz.watch_store.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.hasSize;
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
                .andExpect(jsonPath("$.gender").value("MALE"))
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
                { "name": "Speedmaster", "brand": "Omega", "price": "5300.00", "gender": "FEMALE", "movement": "MECHANICAL",
                  "color": "Silver", "caseSize": "42.0" }
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(productId))
                .andExpect(jsonPath("$.name").value("Speedmaster"))
                .andExpect(jsonPath("$.brand").value("Omega"))
                .andExpect(jsonPath("$.price").value("5300.00"))
                .andExpect(jsonPath("$.gender").value("FEMALE"))
                .andExpect(jsonPath("$.movement").value("MECHANICAL"))
                .andExpect(jsonPath("$.color").value("Silver"))
                .andExpect(jsonPath("$.caseSize").value("42.0"))
                .andExpect(jsonPath("$.availableQuantity").value(5));
    }

    // ---------- details ----------

    @Test
    void create_withDetails_returnsThemByGet() throws Exception {
        String response = createProductRequest("""
                { "name": "Seamaster 300", "brand": "Omega", "price": "249.00", "gender": "MALE", "movement": "QUARTZ",
                  "color": "Black", "caseSize": "40.0", "details": "Steel case", "initialQuantity": 5 }
                """)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        mockMvc.perform(get("/api/products/{id}", idFrom(response)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.details").value("Steel case"));
    }

    @Test
    void update_savesDetailsTrimmed_andBlankClearsThem() throws Exception {
        Long productId = createProduct("Seamaster 300", "Omega", 5);
        expectDetailsNull(productId);

        updateProduct(productId, productJsonWithDetails("  Steel case  ")).andExpect(status().isOk());
        mockMvc.perform(get("/api/products/{id}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.details").value("Steel case"));

        updateProduct(productId, productJsonWithDetails("   ")).andExpect(status().isOk());
        expectDetailsNull(productId);
    }

    @Test
    void update_detailsOver1000Characters_returns400() throws Exception {
        Long productId = createProduct("Seamaster 300", "Omega", 5);

        updateProduct(productId, productJsonWithDetails("a".repeat(1001)))
                .andExpect(status().isBadRequest());
    }

    private void expectDetailsNull(Long productId) throws Exception {
        mockMvc.perform(get("/api/products/{id}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.details", nullValue()));
    }

    private static String productJsonWithDetails(String details){
        return """
                { "name": "Seamaster 300", "brand": "Omega", "price": "249.00", "gender": "MALE", "movement": "QUARTZ",
                  "color": "Black", "caseSize": "40.0", "details": "%s" }
                """.formatted(details);
    }

    // ---------- delete ----------

    @Test
    void delete_returns204_andHidesTheProduct() throws Exception {
        Long productId = createProduct("---Seamaster 300---", "Omega", 5);

        mockMvc.perform(delete("/api/admin/products/{id}", productId).cookie(ownerCookie()))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        mockMvc.perform(get("/api/products/{id}", productId))
                .andExpect(status().isNotFound());

        // Hidden, not erased: both rows are still in the database
        assertThat(countRows("products", "id", productId)).isEqualTo(1);
        assertThat(countRows("inventory", "product_id", productId)).isEqualTo(1);
    }

    @Test
    void hiddenProduct_isLeftOutOfListSearchAndBrands() throws Exception {
        createProduct("Seamaster", "Omega", 5);
        Long hiddenId = createProduct("Submariner", "Rolex", 3);
        hideProduct(hiddenId);

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name").value("Seamaster"));

        mockMvc.perform(get("/api/products/search").param("searchText", "rolex"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));

        mockMvc.perform(get("/api/products/brands"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0]").value("Omega"));
    }

    // ---------- hidden list ----------

    @Test
    void listHidden_returnsOnlyHiddenProducts() throws Exception {
        Long inStockId = createProduct("Seamaster", "Omega", 5);
        createProduct("Submariner", "Rolex", 3);
        Long outOfStockId = createProduct("Speedmaster", "Omega", 0);
        hideProduct(inStockId);
        hideProduct(outOfStockId);

        // Hidden products are listed whether they are in stock or not
        mockMvc.perform(get("/api/admin/products/hidden").cookie(ownerCookie()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].name").value("Speedmaster"))
                .andExpect(jsonPath("$.content[1].name").value("Seamaster"))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    // ---------- restore ----------

    @Test
    void restore_returnsProduct_andMakesItVisibleAgain() throws Exception {
        Long productId = createProduct("Seamaster", "Omega", 5);
        hideProduct(productId);

        mockMvc.perform(post("/api/admin/products/{id}/restore", productId).cookie(ownerCookie()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(productId))
                .andExpect(jsonPath("$.name").value("Seamaster"))
                .andExpect(jsonPath("$.availableQuantity").value(5));

        mockMvc.perform(get("/api/products/{id}", productId))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/admin/products/hidden").cookie(ownerCookie()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void restore_whenProductIsNotHidden_returns404() throws Exception {
        Long productId = createProduct("Seamaster", "Omega", 5);

        mockMvc.perform(post("/api/admin/products/{id}/restore", productId).cookie(ownerCookie()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("NOT_FOUND"));
    }

    // ---------- out of stock list ----------

    @Test
    void listOutOfStock_returnsOnlyOutOfStockProducts() throws Exception {
        createProduct("Seamaster", "Omega", 5);
        createProduct("Submariner", "Rolex", 0);
        Long hiddenId = createProduct("Speedmaster", "Omega", 0);
        hideProduct(hiddenId);

        // The in-stock Seamaster and the hidden Speedmaster are left out
        mockMvc.perform(get("/api/admin/products/out-of-stock").cookie(ownerCookie()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name").value("Submariner"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    private void hideProduct(Long productId) throws Exception {
        mockMvc.perform(delete("/api/admin/products/{id}", productId).cookie(ownerCookie()))
                .andExpect(status().isNoContent());
    }

    private ResultActions createProductRequest(String body) throws Exception {
        return mockMvc.perform(post("/api/admin/products").cookie(ownerCookie())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions updateProduct(Long productId, String body) throws Exception {
        return mockMvc.perform(put("/api/admin/products/{id}", productId).cookie(ownerCookie())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private int countRows(String table, String idColumn, Long id){
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM " + table + " WHERE " + idColumn + " = ?", Integer.class, id);
    }
}
