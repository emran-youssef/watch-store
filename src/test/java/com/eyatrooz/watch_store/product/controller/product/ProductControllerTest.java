package com.eyatrooz.watch_store.product.controller.product;

import com.eyatrooz.watch_store.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
                .andExpect(jsonPath("$.gender").value("MALE"))
                .andExpect(jsonPath("$.movement").value("QUARTZ"))
                .andExpect(jsonPath("$.color").value("Black"))
                .andExpect(jsonPath("$.caseSize").value("40.0"))
                .andExpect(jsonPath("$.availableQuantity").value(5))
                .andExpect(jsonPath("$.thumbnailUrl", nullValue()));
    }

    // ---------- list ----------

    @Test
    void list_returnsOnlyInStockProducts() throws Exception {
        createProduct("Seamaster", "Omega", 5);
        createProduct("Submariner", "Rolex", 3);
        createProduct("Speedmaster", "Omega", 0);

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].name").value("Submariner"))
                .andExpect(jsonPath("$.content[1].name").value("Seamaster"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    // ---------- search ----------

    @Test
    void search_matchesNameOrBrand() throws Exception {
        createProduct("Seamaster", "Omega", 5);
        createProduct("Submariner", "Rolex", 3);
        createProduct("Speedmaster", "Omega", 0);

        // By brand, ignoring case; the out-of-stock Speedmaster is left out
        mockMvc.perform(get("/api/products/search").param("searchText", "omega"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name").value("Seamaster"))
                .andExpect(jsonPath("$.totalElements").value(1));

        // By part of the name
        mockMvc.perform(get("/api/products/search").param("searchText", "mari"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name").value("Submariner"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void search_brandAndGenderWord_returnsThatBrandForThatGender() throws Exception {
        createGenderProducts();

        mockMvc.perform(get("/api/products/search").param("searchText", "rolex men"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name").value("Submariner"));
    }

    @Test
    void search_onlyGenderWord_returnsAllBrandsForThatGender() throws Exception {
        createGenderProducts();

        mockMvc.perform(get("/api/products/search").param("searchText", "men"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].name").value("Seamaster"))
                .andExpect(jsonPath("$.content[1].name").value("Submariner"));
    }

    @Test
    void search_womenOrLadies_returnsOnlyWomensWatches() throws Exception {
        createGenderProducts();

        for (String text : List.of("women", "ladies")) {
            mockMvc.perform(get("/api/products/search").param("searchText", text))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(2)))
                    .andExpect(jsonPath("$.content[0].name").value("Constellation"))
                    .andExpect(jsonPath("$.content[1].name").value("Datejust"));
        }
    }

    @Test
    void search_bothGenderWords_ignoresGender() throws Exception {
        createGenderProducts();

        mockMvc.perform(get("/api/products/search").param("searchText", "rolex men women"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].name").value("Datejust"))
                .andExpect(jsonPath("$.content[1].name").value("Submariner"));
    }

    // Two Rolex and two Omega watches, one men's and one women's each
    private void createGenderProducts() throws Exception {
        createProduct("Submariner", "Rolex", "MALE", 3);
        createProduct("Datejust", "Rolex", "FEMALE", 3);
        createProduct("Seamaster", "Omega", "MALE", 5);
        createProduct("Constellation", "Omega", "FEMALE", 5);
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

        // The out-of-stock Speedmaster is left out
        mockMvc.perform(get("/api/products").param("brand", "omega"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name").value("Seamaster"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    // ---------- list by gender ----------

    @Test
    void listByGender_returnsOnlyThatGender() throws Exception {
        createProduct("Seamaster", "Omega", "MALE", 5);
        createProduct("Constellation", "Omega", "FEMALE", 3);
        createProduct("Datejust", "Rolex", "FEMALE", 0);

        // The out-of-stock Datejust is left out
        mockMvc.perform(get("/api/products").param("gender", "FEMALE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name").value("Constellation"))
                .andExpect(jsonPath("$.content[0].gender").value("FEMALE"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    // ---------- list by brand and gender ----------

    @Test
    void listByBrandAndGender_returnsOnlyProductsMatchingBoth() throws Exception {
        createProduct("Seamaster", "Omega", "MALE", 5);
        createProduct("Constellation", "Omega", "FEMALE", 3);
        createProduct("Datejust", "Rolex", "FEMALE", 2);

        // Omega alone would also match the Seamaster, and FEMALE alone the Datejust
        mockMvc.perform(get("/api/products").param("brand", "omega").param("gender", "FEMALE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name").value("Constellation"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    // ---------- list by movement ----------

    @Test
    void listByMovement_returnsOnlyThatMovement() throws Exception {
        createProductWithMovement("Seamaster", "MECHANICAL", 5);
        createProductWithMovement("F-91W", "QUARTZ", 5);
        createProductWithMovement("Speedmaster", "MECHANICAL", 0);

        // The out-of-stock Speedmaster is left out
        mockMvc.perform(get("/api/products").param("movement", "MECHANICAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name").value("Seamaster"))
                .andExpect(jsonPath("$.content[0].movement").value("MECHANICAL"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    // ---------- list sorted by price ----------

    @Test
    void listSortedByPriceDesc_returnsMostExpensiveFirst() throws Exception {
        createProductWithPrice("Speedmaster", "300.00", 5);
        createProductWithPrice("Daytona", "900.00", 5);
        createProductWithPrice("Seamaster", "300.00", 5);

        // At the same price the newer Seamaster comes before the Speedmaster
        mockMvc.perform(get("/api/products").param("gender", "MALE").param("sort", "PRICE_DESC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(3)))
                .andExpect(jsonPath("$.content[0].name").value("Daytona"))
                .andExpect(jsonPath("$.content[1].name").value("Seamaster"))
                .andExpect(jsonPath("$.content[2].name").value("Speedmaster"))
                .andExpect(jsonPath("$.totalElements").value(3));
    }

    @Test
    void listSortedByPriceAsc_returnsCheapestFirst() throws Exception {
        createProductWithPrice("Speedmaster", "300.00", 5);
        createProductWithPrice("Daytona", "900.00", 5);
        createProductWithPrice("Seamaster", "300.00", 5);

        // At the same price the newer Seamaster comes before the Speedmaster
        mockMvc.perform(get("/api/products").param("gender", "MALE").param("sort", "PRICE_ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(3)))
                .andExpect(jsonPath("$.content[0].name").value("Seamaster"))
                .andExpect(jsonPath("$.content[1].name").value("Speedmaster"))
                .andExpect(jsonPath("$.content[2].name").value("Daytona"))
                .andExpect(jsonPath("$.totalElements").value(3));
    }

    // ---------- list by max price ----------

    @Test
    void listByMaxPrice_returnsOnlyCheaperProducts_andLeavesOutTheExactPrice() throws Exception {
        createProductWithPrice("F-91W", "49.99", 5);
        createProductWithPrice("Tank", "99.99", 5);
        createProductWithPrice("Presage", "100.00", 5);
        createProductWithPrice("Seamaster", "150.00", 5);
        createProductWithPrice("Speedmaster", "80.00", 0);

        // Presage at exactly 100 is left out, and so is the out-of-stock Speedmaster
        mockMvc.perform(get("/api/products").param("maxPrice", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].name").value("Tank"))
                .andExpect(jsonPath("$.content[1].name").value("F-91W"))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    // ---------- list by price range ----------

    @Test
    void listByPriceRange_includesTheMinPrice_andLeavesOutTheMaxPrice() throws Exception {
        createProductWithPrice("F-91W", "99.99", 5);
        createProductWithPrice("Presage", "100.00", 5);
        createProductWithPrice("Tank", "199.99", 5);
        createProductWithPrice("Seamaster", "200.00", 5);
        createProductWithPrice("Speedmaster", "150.00", 0);

        // Presage at exactly 100 is kept; Seamaster at exactly 200 and the out-of-stock Speedmaster are left out
        mockMvc.perform(get("/api/products").param("minPrice", "100").param("maxPrice", "200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].name").value("Tank"))
                .andExpect(jsonPath("$.content[1].name").value("Presage"))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    // ---------- featured ----------

    @Test
    void featured_returnsTheSixMostExpensiveInStockProducts() throws Exception {
        createProductWithPrice("F-91W", "100.00", 5);
        createProductWithPrice("Speedmaster", "300.00", 5);
        createProductWithPrice("Seamaster", "300.00", 5);
        createProductWithPrice("Daytona", "900.00", 5);
        createProductWithPrice("Nautilus", "1000.00", 0);
        createProductWithPrice("Submariner", "500.00", 5);
        createProductWithPrice("Presage", "200.00", 5);
        createProductWithPrice("Tank", "150.00", 5);

        // The out-of-stock Nautilus is left out; at the same price the newer Seamaster comes before the Speedmaster;
        // the F-91W is seventh, so it doesn't make the six
        mockMvc.perform(get("/api/products/featured"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(6)))
                .andExpect(jsonPath("$[0].name").value("Daytona"))
                .andExpect(jsonPath("$[0].price").value("900.00"))
                .andExpect(jsonPath("$[1].name").value("Submariner"))
                .andExpect(jsonPath("$[2].name").value("Seamaster"))
                .andExpect(jsonPath("$[3].name").value("Speedmaster"))
                .andExpect(jsonPath("$[4].name").value("Presage"))
                .andExpect(jsonPath("$[5].name").value("Tank"));
    }

    private void createProductWithMovement(String name, String movement, int quantity) throws Exception {
        mockMvc.perform(post("/api/admin/products").cookie(ownerCookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "%s", "brand": "Omega", "price": "249.00", "gender": "MALE", "movement": "%s",
                                  "color": "Black", "caseSize": "40.0", "initialQuantity": %d }
                                """.formatted(name, movement, quantity)))
                .andExpect(status().isCreated());
    }

    private void createProductWithPrice(String name, String price, int quantity) throws Exception {
        mockMvc.perform(post("/api/admin/products").cookie(ownerCookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "%s", "brand": "Omega", "price": "%s", "gender": "MALE", "movement": "QUARTZ",
                                  "color": "Black", "caseSize": "40.0", "initialQuantity": %d }
                                """.formatted(name, price, quantity)))
                .andExpect(status().isCreated());
    }
}
