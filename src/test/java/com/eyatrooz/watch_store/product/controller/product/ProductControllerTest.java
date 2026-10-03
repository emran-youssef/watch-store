package com.eyatrooz.watch_store.product.controller.product;

import com.eyatrooz.watch_store.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProductControllerTest extends IntegrationTest {

    // ---------- get ----------
    @Test
    void get_returnsProduct() throws Exception {
        Long productId = createProduct("Seamaster 300", "Omega", 5);

        mockMvc.perform(get("/api/products/{id}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(productId))
                .andExpect(jsonPath("$.name").value("Seamaster 300"))
                .andExpect(jsonPath("$.brand").value("Omega"))
                .andExpect(jsonPath("$.price").value("249.00"))
                .andExpect(jsonPath("$.movement").value("QUARTZ"))
                .andExpect(jsonPath("$.color").value("Black"))
                .andExpect(jsonPath("$.caseSize").value("40.0"))
                .andExpect(jsonPath("$.availableQuantity").value(5))
                .andExpect(jsonPath("$.thumbnailUrl", nullValue()));
    }

    // ---------- list ----------

    @Test
    void list_returnsFirstPage() throws Exception {
        createProduct("Seamaster", "Omega", 5);
        createProduct("Submariner", "Rolex", 3);
        createProduct("Speedmaster", "Omega", 0);

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(3)))
                .andExpect(jsonPath("$.content[0].name").value("Seamaster"))
                .andExpect(jsonPath("$.content[1].name").value("Submariner"))
                .andExpect(jsonPath("$.content[2].name").value("Speedmaster"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(12))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    // ---------- search ----------

    @Test
    void search_matchesNameOrBrand() throws Exception {
        createProduct("Seamaster", "Omega", 5);
        createProduct("Submariner", "Rolex", 3);
        createProduct("Speedmaster", "Omega", 0);

        // By brand, ignoring case
        mockMvc.perform(get("/api/products/search").param("searchText", "omega"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].name").value("Seamaster"))
                .andExpect(jsonPath("$.content[1].name").value("Speedmaster"))
                .andExpect(jsonPath("$.totalElements").value(2));

        // By part of the name
        mockMvc.perform(get("/api/products/search").param("searchText", "mari"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name").value("Submariner"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    // ---------- brands ----------

    @Test
    void brands_returnsDistinctBrandsSorted() throws Exception {
        createProduct("Seamaster", "Omega", 5);
        createProduct("Submariner", "Rolex", 3);
        createProduct("Speedmaster", "Omega", 0);
        createProduct("Presage", "Seiko", 2);

        mockMvc.perform(get("/api/products/brands"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", contains("Omega", "Rolex", "Seiko")));
    }

    // !!!!!!!!!! CHECK: relies on MySQL comparing text ignoring case (collation utf8mb4_0900_ai_ci).
    // !!!!!!!!!! If this fails, change findDistinctBrands to GROUP BY LOWER(p.brand) so "Rolex" and "rolex" give one tile.
    @Test
    void brands_ignoresCase() throws Exception {
        createProduct("Submariner", "Rolex", 3);
        createProduct("Datejust", "rolex", 2);

        String response = mockMvc.perform(get("/api/products/brands"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        List<String> brands = JsonPath.read(response, "$");

        assertThat(brands)
                .as("!!!!!!!!!! BRANDS NOT DE-DUPLICATED IGNORING CASE: \"Rolex\" and \"rolex\" came back as separate brands."
                        + " Change findDistinctBrands to GROUP BY LOWER(p.brand) !!!!!!!!!!")
                .hasSize(1);
        assertThat(brands.get(0)).isEqualToIgnoringCase("Rolex");
    }

    // ---------- list by brand ----------

    @Test
    void listByBrand_returnsOnlyThatBrand() throws Exception {
        createProduct("Seamaster", "Omega", 5);
        createProduct("Submariner", "Rolex", 3);
        createProduct("Speedmaster", "Omega", 0);

        mockMvc.perform(get("/api/products").param("brand", "omega"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].name").value("Seamaster"))
                .andExpect(jsonPath("$.content[1].name").value("Speedmaster"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1));
    }
}
