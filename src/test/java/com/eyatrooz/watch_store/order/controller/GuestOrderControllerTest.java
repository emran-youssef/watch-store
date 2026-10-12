package com.eyatrooz.watch_store.order.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GuestOrderControllerTest extends OrderTestSupport {

    // ---------- place order ----------

    @Test
    void placeOrder_returns201_decreasesStock_andSavesTheGuestDetails() throws Exception {
        Long productId = createProduct("Seamaster", "Omega", 5);

        placeGuestOrder(guestOrder(item(productId, 2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isString())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.paymentMethod").value("CASH"))
                .andExpect(jsonPath("$.total").value("498.00"))
                .andExpect(jsonPath("$.phone").value(PHONE))
                .andExpect(jsonPath("$.deliveryAddress.city").value("Amman"))
                .andExpect(jsonPath("$.deliveryAddress.street").value("Rainbow Street"))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].productId").value(productId))
                .andExpect(jsonPath("$.items[0].productName").value("Seamaster"))
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.items[0].unitPrice").value("249.00"));

        assertThat(stockOf(productId)).isEqualTo(3);

        // A guest order has no user, only the guest's name and email
        var order = jdbcTemplate.queryForMap("SELECT user_id, guest_full_name, guest_email FROM orders");
        assertThat(order.get("user_id")).isNull();
        assertThat(order.get("guest_full_name")).isEqualTo("Sara Haddad");
        assertThat(order.get("guest_email")).isEqualTo("sara@example.com");
    }

    @Test
    void placeOrder_notEnoughStock_rejectsTheWholeOrder_andDecreasesNothing() throws Exception {
        Long inStockId = createProduct("Seamaster", "Omega", 5);
        Long shortId = createProduct("Speedmaster", "Omega", 1);

        placeGuestOrder(guestOrder(item(inStockId, 2) + ", " + item(shortId, 2)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("OUT_OF_STOCK"))
                .andExpect(jsonPath("$.message").value("Not enough stock for Speedmaster"));

        // The first product's decrease was undone with the rest
        assertThat(stockOf(inStockId)).isEqualTo(5);
        assertThat(stockOf(shortId)).isEqualTo(1);
        assertThat(countOrders()).isZero();
    }

    @Test
    void placeOrder_returnsTheCancelWindow() throws Exception {
        Long productId = createProduct("Seamaster", "Omega", 5);

        String response = placeGuestOrder(guestOrder(item(productId, 1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();

        Instant createdAt = Instant.parse(JsonPath.read(response, "$.createdAt"));
        Instant cancelWindowEndsAt = Instant.parse(JsonPath.read(response, "$.cancelWindowEndsAt"));
        Instant serverTime = Instant.parse(JsonPath.read(response, "$.serverTime"));

        // The window is 10 seconds: an order created at 12:00:00 can be cancelled until 12:00:10
        assertThat(cancelWindowEndsAt).isEqualTo(createdAt.plusSeconds(10));
        assertThat(serverTime).isAfterOrEqualTo(createdAt);
    }

    // ---------- get one order ----------

    @Test
    void get_returnsAGuestOrder_andHidesACustomersOrder() throws Exception {
        Long productId = createProduct("Seamaster", "Omega", 5);

        String guestResponse = placeGuestOrder(guestOrder(item(productId, 1)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String guestOrderId = JsonPath.read(guestResponse, "$.id");

        getGuestOrder(guestOrderId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(guestOrderId))
                .andExpect(jsonPath("$.items", hasSize(1)));

        // A registered customer's order can't be opened through the guest link
        Long userId = registerCustomer("omar@example.com");
        putInCart(userId, productId, 1);
        String customerOrderId = placeOrderId(userId, ORDER_WITH_NEW_ADDRESS);

        getGuestOrder(customerOrderId)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Couldn't find this order"));
    }

    // ---------- cancel and confirm ----------

    @Test
    void cancel_inTheWindow_givesTheStockBack_andCantCancelACustomersOrder() throws Exception {
        Long productId = createProduct("Seamaster", "Omega", 5);
        String guestOrderId = placeGuestOrderId(guestOrder(item(productId, 2)));

        assertThat(stockOf(productId)).isEqualTo(3);

        cancelGuestOrder(guestOrderId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(guestOrderId))
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelledBy").value("CUSTOMER"));

        assertThat(stockOf(productId)).isEqualTo(5);

        // A registered customer's order can't be cancelled through the guest link
        Long userId = registerCustomer("omar@example.com");
        putInCart(userId, productId, 1);
        String customerOrderId = placeOrderId(userId, ORDER_WITH_NEW_ADDRESS);

        cancelGuestOrder(customerOrderId)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("NOT_FOUND"));

        assertThat(stockOf(productId)).isEqualTo(4);
    }

    @Test
    void cancel_afterTheWindow_returns409_andKeepsTheStock() throws Exception {
        Long productId = createProduct("Seamaster", "Omega", 5);
        String guestOrderId = placeGuestOrderId(guestOrder(item(productId, 2)));

        makeOrdersOlder(11);

        cancelGuestOrder(guestOrderId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("CANCEL_WINDOW_CLOSED"));

        assertThat(stockOf(productId)).isEqualTo(3);
    }

    @Test
    void confirm_confirmsTheGuestOrder_andACancelAfterItIsRefused() throws Exception {
        Long productId = createProduct("Seamaster", "Omega", 5);
        String guestOrderId = placeGuestOrderId(guestOrder(item(productId, 2)));

        confirmGuestOrder(guestOrderId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        cancelGuestOrder(guestOrderId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("INVALID_STATUS_TRANSITION"));

        assertThat(stockOf(productId)).isEqualTo(3);
    }

    // ---------- helpers ----------

    // Places a guest order that must succeed and returns its id
    private String placeGuestOrderId(String body) throws Exception {
        String response = placeGuestOrder(body)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        return JsonPath.read(response, "$.id");
    }

    private ResultActions cancelGuestOrder(String orderId) throws Exception {
        return mockMvc.perform(post("/api/guest/orders/{id}/cancel", orderId));
    }

    private ResultActions confirmGuestOrder(String orderId) throws Exception {
        return mockMvc.perform(post("/api/guest/orders/{id}/confirm", orderId));
    }

    private static String item(Long productId, int quantity){
        return """
                { "productId": %d, "quantity": %d }
                """.formatted(productId, quantity);
    }

    private static String guestOrder(String items){
        return """
                { "fullName": "Sara Haddad", "email": "sara@example.com", "phone": "%s",
                  "address": %s, "items": [ %s ] }
                """.formatted(PHONE, ADDRESS, items);
    }

    private ResultActions getGuestOrder(String orderId) throws Exception {
        return mockMvc.perform(get("/api/guest/orders/{id}", orderId));
    }
}
