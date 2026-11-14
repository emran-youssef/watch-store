package com.eyatrooz.watch_store.order.controller;

import com.eyatrooz.watch_store.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// The steps the customer and guest order tests share
abstract class OrderTestSupport extends IntegrationTest {

    protected static final String PHONE = "0791234567";

    protected static final String ADDRESS = """
            { "city": "Amman", "street": "Rainbow Street", "buildingNumber": "12", "notes": "Second floor" }
            """;

    // A customer's order with a new address that is not saved
    protected static final String ORDER_WITH_NEW_ADDRESS = """
            { "newAddress": %s, "phone": "%s" }
            """.formatted(ADDRESS, PHONE);

    protected void createProfile(Long userId) throws Exception {
        mockMvc.perform(post("/api/profile").cookie(loginAs(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "firstName": "Sara", "lastName": "Haddad", "phone": "%s" }
                                """.formatted(PHONE)))
                .andExpect(status().isCreated());
    }

    // A customer who can place an order: registered, with a profile
    protected Long registerCustomer(String email) throws Exception {
        Long userId = registerUser(email);
        createProfile(userId);
        return userId;
    }

    // Saves an address for the customer and returns its id
    protected Long createAddress(Long userId) throws Exception {
        String response = mockMvc.perform(post("/api/addresses").cookie(loginAs(userId))
                        .contentType(MediaType.APPLICATION_JSON).content(ADDRESS))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        return idFrom(response);
    }

    protected void putInCart(Long userId, Long productId, int quantity) throws Exception {
        mockMvc.perform(post("/api/cart/items").cookie(loginAs(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "productId": %d, "quantity": %d }
                                """.formatted(productId, quantity)))
                .andExpect(status().isOk());
    }

    protected ResultActions getCart(Long userId) throws Exception {
        return mockMvc.perform(get("/api/cart").cookie(loginAs(userId)));
    }

    // The owner sets a product's stock to an exact number
    protected void setStock(Long productId, int quantity) throws Exception {
        mockMvc.perform(put("/api/admin/products/{id}/inventory", productId).cookie(ownerCookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "quantity": %d }
                                """.formatted(quantity)))
                .andExpect(status().isOk());
    }

    protected ResultActions placeOrder(Long userId, String body) throws Exception {
        return placeOrder(userId, UUID.randomUUID(), body);
    }

    // Places an order with a key chosen by the test
    protected ResultActions placeOrder(Long userId, UUID idempotencyKey, String body) throws Exception {
        return mockMvc.perform(post("/api/orders").cookie(loginAs(userId))
                .header("Idempotency-Key", idempotencyKey)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    // Places an order that must succeed and returns its id
    protected String placeOrderId(Long userId, String body) throws Exception {
        String response = placeOrder(userId, body)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        return JsonPath.read(response, "$.id");
    }

    protected ResultActions placeGuestOrder(String body) throws Exception {
        return mockMvc.perform(post("/api/guest/orders")
                .header("Idempotency-Key", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    protected ResultActions cancelOrder(Long userId, String orderId) throws Exception {
        return mockMvc.perform(post("/api/orders/{id}/cancel", orderId).cookie(loginAs(userId)));
    }

    protected ResultActions confirmOrder(Long userId, String orderId) throws Exception {
        return mockMvc.perform(post("/api/orders/{id}/confirm", orderId).cookie(loginAs(userId)));
    }

    // Moves every order's creation time back, so its cancel window is over without waiting
    protected void makeOrdersOlder(int seconds){
        jdbcTemplate.update("UPDATE orders SET created_at = DATE_SUB(created_at, INTERVAL ? SECOND)", seconds);
    }

    // Saves an image row for the product; the first one added is its thumbnail
    protected void addImage(Long productId, String imageUrl){
        jdbcTemplate.update("INSERT INTO product_images (product_id, image_url) VALUES (?, ?)", productId, imageUrl);
    }

    protected int stockOf(Long productId){
        return jdbcTemplate.queryForObject(
                "SELECT quantity FROM inventory WHERE product_id = ?", Integer.class, productId);
    }

    protected int countOrders(){
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM orders", Integer.class);
    }
}
