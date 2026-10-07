package com.eyatrooz.watch_store.cart.controller;

import com.eyatrooz.watch_store.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CartControllerTest extends IntegrationTest {

    private static final String ITEM_NOT_FOUND_MESSAGE = "Couldn't find this item in your cart";
    private static final String NOT_AVAILABLE_MESSAGE = "This product is not available anymore";

    // ---------- add to cart ----------

    @Test
    void addToCart_returnsCart_withTheNewItem() throws Exception {
        Long userId = registerUser("sara@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);

        addToCart(userId, productId, 2)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].id").isNumber())
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.items[0].available").value(true))
                .andExpect(jsonPath("$.items[0].product.id").value(productId))
                .andExpect(jsonPath("$.items[0].product.name").value("Seamaster"))
                .andExpect(jsonPath("$.subtotal").value("498.00"));
    }

    @Test
    void addToCart_sameProductAgain_raisesTheQuantity() throws Exception {
        Long userId = registerUser("sara@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);

        addToCart(userId, productId, 2).andExpect(status().isOk());

        addToCart(userId, productId, 1)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].quantity").value(3))
                .andExpect(jsonPath("$.subtotal").value("747.00"));
    }

    @Test
    void addToCart_overStock_returns409_andLeavesTheCartUnchanged() throws Exception {
        Long userId = registerUser("sara@example.com");
        Long productId = createProduct("Seamaster", "Omega", 3);

        // Nothing in the cart yet
        addToCart(userId, productId, 4)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("OUT_OF_STOCK"))
                .andExpect(jsonPath("$.message").value("Only 3 left in stock"));

        // Some already in the cart
        addToCart(userId, productId, 2).andExpect(status().isOk());

        addToCart(userId, productId, 2)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("OUT_OF_STOCK"))
                .andExpect(jsonPath("$.message").value("Only 3 left in stock, and you already have 2 in your cart"));

        getCart(userId)
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].quantity").value(2));
    }

    @Test
    void addToCart_hiddenProduct_returns404() throws Exception {
        Long userId = registerUser("sara@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);
        hideProduct(productId);

        addToCart(userId, productId, 1)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("NOT_FOUND"));
    }

    @Test
    void addToCart_quantityBelowOne_returns400() throws Exception {
        Long userId = registerUser("sara@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);

        addToCart(userId, productId, 0)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("quantity"));
    }

    // ---------- get cart ----------

    @Test
    void get_withoutCart_returnsEmptyCart() throws Exception {
        Long userId = registerUser("sara@example.com");

        getCart(userId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)))
                .andExpect(jsonPath("$.subtotal").value("0.00"));

        // Looking at the cart doesn't create one
        assertThat(countCarts(userId)).isZero();
    }

    @Test
    void get_returnsItemsOldestFirst_withSubtotal() throws Exception {
        Long userId = registerUser("sara@example.com");
        Long seamasterId = createProduct("Seamaster", "Omega", 5);
        Long submarinerId = createProduct("Submariner", "Rolex", 3);

        addToCart(userId, seamasterId, 2).andExpect(status().isOk());
        addToCart(userId, submarinerId, 1).andExpect(status().isOk());

        getCart(userId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].product.id").value(seamasterId))
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.items[0].product.availableQuantity").value(5))
                .andExpect(jsonPath("$.items[1].product.id").value(submarinerId))
                .andExpect(jsonPath("$.items[1].quantity").value(1))
                .andExpect(jsonPath("$.subtotal").value("747.00"));
    }

    @Test
    void get_hiddenProduct_isUnavailable_andLeftOutOfSubtotal() throws Exception {
        Long userId = registerUser("sara@example.com");
        Long seamasterId = createProduct("Seamaster", "Omega", 5);
        Long submarinerId = createProduct("Submariner", "Rolex", 3);

        addToCart(userId, seamasterId, 2).andExpect(status().isOk());
        addToCart(userId, submarinerId, 1).andExpect(status().isOk());
        hideProduct(seamasterId);

        getCart(userId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].available").value(false))
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.items[1].available").value(true))
                .andExpect(jsonPath("$.subtotal").value("249.00"));
    }

    // ---------- change quantity ----------

    @Test
    void updateCartItem_replacesTheQuantity() throws Exception {
        Long userId = registerUser("sara@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);
        Long itemId = addToCartAndGetItemId(userId, productId, 2);

        updateCartItem(userId, itemId, 4)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].id").value(itemId))
                .andExpect(jsonPath("$.items[0].quantity").value(4))
                .andExpect(jsonPath("$.subtotal").value("996.00"));
    }

    @Test
    void updateCartItem_overStock_returns409_andKeepsTheQuantity() throws Exception {
        Long userId = registerUser("sara@example.com");
        Long productId = createProduct("Seamaster", "Omega", 3);
        Long itemId = addToCartAndGetItemId(userId, productId, 2);

        updateCartItem(userId, itemId, 4)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("OUT_OF_STOCK"))
                .andExpect(jsonPath("$.message").value("Only 3 left in stock"));

        getCart(userId)
                .andExpect(jsonPath("$.items[0].quantity").value(2));
    }

    @Test
    void updateCartItem_ofAnotherUser_returns404() throws Exception {
        Long saraId = registerUser("sara@example.com");
        Long omarId = registerUser("omar@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);
        Long saraItemId = addToCartAndGetItemId(saraId, productId, 2);

        // Omar has no cart at all
        updateCartItem(omarId, saraItemId, 1)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(ITEM_NOT_FOUND_MESSAGE));

        // Omar has a cart of his own, but the item is still Sara's
        addToCart(omarId, productId, 1).andExpect(status().isOk());

        updateCartItem(omarId, saraItemId, 1)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(ITEM_NOT_FOUND_MESSAGE));

        getCart(saraId)
                .andExpect(jsonPath("$.items[0].quantity").value(2));
    }

    @Test
    void updateCartItem_hiddenProduct_returns404_andKeepsTheQuantity() throws Exception {
        Long userId = registerUser("sara@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);
        Long itemId = addToCartAndGetItemId(userId, productId, 2);
        hideProduct(productId);

        updateCartItem(userId, itemId, 3)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("NOT_FOUND"))
                .andExpect(jsonPath("$.message").value(NOT_AVAILABLE_MESSAGE));

        getCart(userId)
                .andExpect(jsonPath("$.items[0].quantity").value(2));
    }

    // ---------- remove ----------

    @Test
    void removeCartItem_returnsCart_withoutTheItem() throws Exception {
        Long userId = registerUser("sara@example.com");
        Long seamasterId = createProduct("Seamaster", "Omega", 5);
        Long submarinerId = createProduct("Submariner", "Rolex", 3);
        Long seamasterItemId = addToCartAndGetItemId(userId, seamasterId, 2);
        addToCart(userId, submarinerId, 1).andExpect(status().isOk());

        removeCartItem(userId, seamasterItemId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].product.id").value(submarinerId))
                .andExpect(jsonPath("$.subtotal").value("249.00"));

        getCart(userId)
                .andExpect(jsonPath("$.items", hasSize(1)));
    }

    @Test
    void removeCartItem_ofAnotherUser_returns404() throws Exception {
        Long saraId = registerUser("sara@example.com");
        Long omarId = registerUser("omar@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);
        Long saraItemId = addToCartAndGetItemId(saraId, productId, 2);
        addToCart(omarId, productId, 1).andExpect(status().isOk());

        removeCartItem(omarId, saraItemId)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(ITEM_NOT_FOUND_MESSAGE));

        getCart(saraId)
                .andExpect(jsonPath("$.items", hasSize(1)));
    }

    // ---------- across the cart ----------

    @Test
    void addToCart_twice_usesOneCartPerUser() throws Exception {
        Long userId = registerUser("sara@example.com");
        Long seamasterId = createProduct("Seamaster", "Omega", 5);
        Long submarinerId = createProduct("Submariner", "Rolex", 3);

        addToCart(userId, seamasterId, 1).andExpect(status().isOk());
        addToCart(userId, submarinerId, 1).andExpect(status().isOk());

        assertThat(countCarts(userId)).isEqualTo(1);
    }

    @Test
    void cartChanges_leaveTheStockUntouched() throws Exception {
        Long userId = registerUser("sara@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);

        Long itemId = addToCartAndGetItemId(userId, productId, 2);
        updateCartItem(userId, itemId, 4).andExpect(status().isOk());
        removeCartItem(userId, itemId).andExpect(status().isOk());

        mockMvc.perform(get("/api/products/{id}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableQuantity").value(5));
    }

    // ---------- helpers ----------

    private ResultActions addToCart(Long userId, Long productId, int quantity) throws Exception {
        return mockMvc.perform(post("/api/cart/items")
                .param("userId", userId.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "productId": %d, "quantity": %d }
                        """.formatted(productId, quantity)));
    }

    // Adds the product to the cart and returns the id of its cart item
    private Long addToCartAndGetItemId(Long userId, Long productId, int quantity) throws Exception {
        String response = addToCart(userId, productId, quantity)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        List<Number> itemIds = JsonPath.read(response, "$.items[?(@.product.id == %d)].id".formatted(productId));
        return itemIds.get(0).longValue();
    }

    private ResultActions getCart(Long userId) throws Exception {
        return mockMvc.perform(get("/api/cart").param("userId", userId.toString()));
    }

    private ResultActions updateCartItem(Long userId, Long itemId, int quantity) throws Exception {
        return mockMvc.perform(put("/api/cart/items/{itemId}", itemId)
                .param("userId", userId.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "quantity": %d }
                        """.formatted(quantity)));
    }

    private ResultActions removeCartItem(Long userId, Long itemId) throws Exception {
        return mockMvc.perform(delete("/api/cart/items/{itemId}", itemId).param("userId", userId.toString()));
    }

    private void hideProduct(Long productId) throws Exception {
        mockMvc.perform(delete("/api/admin/products/{id}", productId))
                .andExpect(status().isNoContent());
    }

    private int countCarts(Long userId){
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM carts WHERE user_id = ?", Integer.class, userId);
    }
}
