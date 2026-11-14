package com.eyatrooz.watch_store.order.controller;

import com.jayway.jsonpath.JsonPath;
import com.eyatrooz.watch_store.order.job.AutoConfirmOrdersJob;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OrderControllerTest extends OrderTestSupport {

    @Autowired
    private AutoConfirmOrdersJob autoConfirmOrdersJob;

    // ---------- place order ----------

    @Test
    void placeOrder_withSavedAddress_returns201_decreasesStock_andKeepsTheCart() throws Exception {
        Long userId = registerCustomer("sara@example.com");
        Long addressId = createAddress(userId);
        Long productId = createProduct("Seamaster", "Omega", 5);
        putInCart(userId, productId, 2);

        placeOrder(userId, orderWithAddressId(addressId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isString())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.paymentMethod").value("CASH"))
                .andExpect(jsonPath("$.createdAt").isString())
                .andExpect(jsonPath("$.cancelledBy").value(nullValue()))
                .andExpect(jsonPath("$.total").value("498.00"))
                .andExpect(jsonPath("$.phone").value(PHONE))
                .andExpect(jsonPath("$.deliveryAddress.city").value("Amman"))
                .andExpect(jsonPath("$.deliveryAddress.street").value("Rainbow Street"))
                .andExpect(jsonPath("$.deliveryAddress.buildingNumber").value("12"))
                .andExpect(jsonPath("$.deliveryAddress.notes").value("Second floor"))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].productId").value(productId))
                .andExpect(jsonPath("$.items[0].productName").value("Seamaster"))
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.items[0].unitPrice").value("249.00"));

        assertThat(stockOf(productId)).isEqualTo(3);

        // The cart is emptied only when the order is confirmed, so the customer can still cancel and keep it
        getCart(userId)
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].product.id").value(productId))
                .andExpect(jsonPath("$.items[0].quantity").value(2));
    }

    @Test
    void placeOrder_sameKeyTwice_returnsTheSameOrder_andPlacesOnlyOne() throws Exception {
        Long userId = registerCustomer("sara@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);
        putInCart(userId, productId, 2);
        UUID key = UUID.randomUUID();

        String firstId = JsonPath.read(placeOrder(userId, key, ORDER_WITH_NEW_ADDRESS)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");

        // A retry with the same key gets the first order back
        placeOrder(userId, key, ORDER_WITH_NEW_ADDRESS)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(firstId));

        assertThat(stockOf(productId)).isEqualTo(3);
        mockMvc.perform(get("/api/orders").cookie(loginAs(userId)))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void placeOrder_withoutKey_returns400_andPlacesNothing() throws Exception {
        Long userId = registerCustomer("sara@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);
        putInCart(userId, productId, 2);

        mockMvc.perform(post("/api/orders").cookie(loginAs(userId))
                        .contentType(MediaType.APPLICATION_JSON).content(ORDER_WITH_NEW_ADDRESS))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("VALIDATION_FAILED"));

        assertThat(stockOf(productId)).isEqualTo(5);
    }

    @Test
    void placeOrder_withNewAddress_andSave_addsTheAddressToTheCustomer() throws Exception {
        Long userId = registerCustomer("sara@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);
        putInCart(userId, productId, 1);

        placeOrder(userId, """
                { "newAddress": %s, "saveAddress": true, "phone": "%s" }
                """.formatted(ADDRESS, PHONE))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.deliveryAddress.city").value("Amman"));

        listAddresses(userId)
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].city").value("Amman"))
                .andExpect(jsonPath("$[0].street").value("Rainbow Street"));
    }

    @Test
    void placeOrder_withNewAddress_withoutSave_addsNoAddress() throws Exception {
        Long userId = registerCustomer("sara@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);
        putInCart(userId, productId, 1);

        placeOrder(userId, ORDER_WITH_NEW_ADDRESS)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.deliveryAddress.city").value("Amman"))
                .andExpect(jsonPath("$.deliveryAddress.street").value("Rainbow Street"));

        listAddresses(userId).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void placeOrder_savePhone_replacesTheProfilePhone_onlyWhenAsked() throws Exception {
        Long userId = registerCustomer("sara@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);

        // A different phone without "save": the order has it, the profile keeps its own
        putInCart(userId, productId, 1);
        placeOrder(userId, """
                { "newAddress": %s, "phone": "0799999999" }
                """.formatted(ADDRESS))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.phone").value("0799999999"));

        getProfile(userId).andExpect(jsonPath("$.phone").value(PHONE));

        // The same with "save": the profile now has the new phone
        putInCart(userId, productId, 1);
        placeOrder(userId, """
                { "newAddress": %s, "phone": "0799999999", "savePhone": true }
                """.formatted(ADDRESS))
                .andExpect(status().isCreated());

        getProfile(userId).andExpect(jsonPath("$.phone").value("0799999999"));
    }

    @Test
    void placeOrder_withoutProfile_returns409() throws Exception {
        Long userId = registerUser("sara@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);
        putInCart(userId, productId, 1);

        placeOrder(userId, ORDER_WITH_NEW_ADDRESS)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("PROFILE_REQUIRED"))
                .andExpect(jsonPath("$.message").value("Please complete your profile before placing an order"));

        assertThat(stockOf(productId)).isEqualTo(5);
    }

    @Test
    void placeOrder_withEmptyCart_returns409() throws Exception {
        Long userId = registerCustomer("sara@example.com");

        placeOrder(userId, ORDER_WITH_NEW_ADDRESS)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("EMPTY_CART"))
                .andExpect(jsonPath("$.message").value("Your cart is empty"));
    }

    @Test
    void placeOrder_notEnoughStock_rejectsTheWholeOrder_andDecreasesNothing() throws Exception {
        Long userId = registerCustomer("sara@example.com");
        Long inStockId = createProduct("Seamaster", "Omega", 5);
        Long shortId = createProduct("Speedmaster", "Omega", 2);
        putInCart(userId, inStockId, 2);
        putInCart(userId, shortId, 2);

        // Stock drops after the product went into the cart
        setStock(shortId, 1);

        placeOrder(userId, ORDER_WITH_NEW_ADDRESS)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("OUT_OF_STOCK"))
                .andExpect(jsonPath("$.message").value("Not enough stock for Speedmaster"));

        // The first product's decrease was undone with the rest
        assertThat(stockOf(inStockId)).isEqualTo(5);
        assertThat(stockOf(shortId)).isEqualTo(1);
        assertThat(countOrders()).isZero();
        getCart(userId).andExpect(jsonPath("$.items", hasSize(2)));
    }

    @Test
    void placeOrder_twoProductsShort_namesBothInOneMessage() throws Exception {
        Long userId = registerCustomer("sara@example.com");
        Long inStockId = createProduct("Seamaster", "Omega", 5);
        Long firstShortId = createProduct("Speedmaster", "Omega", 2);
        Long secondShortId = createProduct("Constellation", "Omega", 2);
        putInCart(userId, inStockId, 1);
        putInCart(userId, firstShortId, 2);
        putInCart(userId, secondShortId, 2);

        // Stock of both drops after they went into the cart
        setStock(firstShortId, 1);
        setStock(secondShortId, 1);

        placeOrder(userId, ORDER_WITH_NEW_ADDRESS)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("OUT_OF_STOCK"))
                .andExpect(jsonPath("$.message").value("Not enough stock for Speedmaster and Constellation"));

        assertThat(stockOf(inStockId)).isEqualTo(5);
        assertThat(stockOf(firstShortId)).isEqualTo(1);
        assertThat(stockOf(secondShortId)).isEqualTo(1);
        assertThat(countOrders()).isZero();
    }

    @Test
    void placeOrder_twoCustomersAndOneUnitLeft_onlyOneOrderIsPlaced() throws Exception {
        Long firstUserId = registerCustomer("sara@example.com");
        Long secondUserId = registerCustomer("omar@example.com");
        Long productId = createProduct("Seamaster", "Omega", 1);
        putInCart(firstUserId, productId, 1);
        putInCart(secondUserId, productId, 1);

        // Both requests wait at the latch, then go at the same moment
        var start = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);
        List<Future<Integer>> results = new ArrayList<>();

        for (Long userId : List.of(firstUserId, secondUserId))
            results.add(executor.submit(() -> {
                start.await();
                return placeOrder(userId, ORDER_WITH_NEW_ADDRESS).andReturn().getResponse().getStatus();
            }));

        start.countDown();

        List<Integer> statuses = new ArrayList<>();
        for (Future<Integer> result : results)
            statuses.add(result.get(30, TimeUnit.SECONDS));
        executor.shutdown();

        assertThat(statuses).containsExactlyInAnyOrder(201, 409);
        assertThat(stockOf(productId)).isZero();
        assertThat(countOrders()).isEqualTo(1);
    }

    @Test
    void placeOrder_keepsThePriceAndName_afterTheProductIsEdited() throws Exception {
        Long userId = registerCustomer("sara@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);
        putInCart(userId, productId, 2);
        String orderId = placeOrderId(userId, ORDER_WITH_NEW_ADDRESS);

        mockMvc.perform(put("/api/admin/products/{id}", productId).cookie(ownerCookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "Seamaster 300", "brand": "Omega", "price": "999.00", "gender": "MALE",
                                  "movement": "QUARTZ", "color": "Black", "caseSize": "40.0" }
                                """))
                .andExpect(status().isOk());

        getOrder(userId, orderId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].productName").value("Seamaster"))
                .andExpect(jsonPath("$.items[0].unitPrice").value("249.00"))
                .andExpect(jsonPath("$.total").value("498.00"));
    }

    @Test
    void placeOrder_returnsTheCancelWindow() throws Exception {
        Long userId = registerCustomer("sara@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);
        putInCart(userId, productId, 1);

        String response = placeOrder(userId, ORDER_WITH_NEW_ADDRESS)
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
    void get_returnsTheCustomersOwnOrder_andHidesItFromAnotherCustomer() throws Exception {
        Long userId = registerCustomer("sara@example.com");
        Long otherUserId = registerCustomer("omar@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);
        putInCart(userId, productId, 1);
        String orderId = placeOrderId(userId, ORDER_WITH_NEW_ADDRESS);

        getOrder(userId, orderId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orderId))
                .andExpect(jsonPath("$.items", hasSize(1)));

        getOrder(otherUserId, orderId)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Couldn't find this order"));
    }

    @Test
    void get_showsTheWatchPhoto() throws Exception {
        Long userId = registerCustomer("sara@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);
        addImage(productId, "https://images.example.com/seamaster-1.jpg");
        addImage(productId, "https://images.example.com/seamaster-2.jpg");
        putInCart(userId, productId, 1);
        String orderId = placeOrderId(userId, ORDER_WITH_NEW_ADDRESS);

        getOrder(userId, orderId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].thumbnailUrl").value("https://images.example.com/seamaster-1.jpg"));
    }

    // ---------- list orders ----------

    @Test
    void list_showsEachWatchWithItsNameAndPhoto() throws Exception {
        Long userId = registerCustomer("sara@example.com");
        Long seamasterId = createProduct("Seamaster", "Omega", 5);
        Long speedmasterId = createProduct("Speedmaster", "Omega", 5);
        addImage(seamasterId, "https://images.example.com/seamaster-1.jpg");
        addImage(seamasterId, "https://images.example.com/seamaster-2.jpg");
        putInCart(userId, seamasterId, 2);
        putInCart(userId, speedmasterId, 1);
        placeOrderId(userId, ORDER_WITH_NEW_ADDRESS);

        mockMvc.perform(get("/api/orders").cookie(loginAs(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].itemCount").value(3))
                .andExpect(jsonPath("$.content[0].items", hasSize(2)))
                // The cart has no fixed order, so each watch is found by its name
                .andExpect(jsonPath("$.content[0].items[?(@.productName == 'Seamaster')].productId")
                        .value(contains(seamasterId.intValue())))
                .andExpect(jsonPath("$.content[0].items[?(@.productName == 'Seamaster')].quantity")
                        .value(contains(2)))
                .andExpect(jsonPath("$.content[0].items[?(@.productName == 'Seamaster')].thumbnailUrl")
                        .value(contains("https://images.example.com/seamaster-1.jpg")))
                .andExpect(jsonPath("$.content[0].items[?(@.productName == 'Speedmaster')].thumbnailUrl")
                        .value(contains(nullValue())));
    }

    // ---------- cancel ----------

    @Test
    void cancel_inTheWindow_cancelsTheOrder_andGivesTheStockBack() throws Exception {
        Long userId = registerCustomer("sara@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);
        putInCart(userId, productId, 2);
        String orderId = placeOrderId(userId, ORDER_WITH_NEW_ADDRESS);

        assertThat(stockOf(productId)).isEqualTo(3);

        cancelOrder(userId, orderId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orderId))
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelledBy").value("CUSTOMER"));

        assertThat(stockOf(productId)).isEqualTo(5);

        // The saved order says the same as the answer
        getOrder(userId, orderId)
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelledBy").value("CUSTOMER"));
    }

    @Test
    void cancel_afterTheWindow_returns409_andKeepsTheStock() throws Exception {
        Long userId = registerCustomer("sara@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);
        putInCart(userId, productId, 2);
        String orderId = placeOrderId(userId, ORDER_WITH_NEW_ADDRESS);

        // The window is 10 seconds, so an order placed 11 seconds ago is too late
        makeOrdersOlder(11);

        cancelOrder(userId, orderId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("CANCEL_WINDOW_CLOSED"))
                .andExpect(jsonPath("$.message").value("The time to cancel this order has ended"));

        assertThat(stockOf(productId)).isEqualTo(3);
    }

    @Test
    void cancel_twice_givesTheStockBackOnlyOnce() throws Exception {
        Long userId = registerCustomer("sara@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);
        putInCart(userId, productId, 2);
        String orderId = placeOrderId(userId, ORDER_WITH_NEW_ADDRESS);

        cancelOrder(userId, orderId).andExpect(status().isOk());

        cancelOrder(userId, orderId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("INVALID_STATUS_TRANSITION"))
                .andExpect(jsonPath("$.message").value("This order can no longer be cancelled"));

        assertThat(stockOf(productId)).isEqualTo(5);
    }

    @Test
    void cancel_anotherCustomersOrder_returns404_andChangesNothing() throws Exception {
        Long userId = registerCustomer("sara@example.com");
        Long otherUserId = registerCustomer("omar@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);
        putInCart(userId, productId, 2);
        String orderId = placeOrderId(userId, ORDER_WITH_NEW_ADDRESS);

        cancelOrder(otherUserId, orderId)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("NOT_FOUND"));

        assertThat(stockOf(productId)).isEqualTo(3);
        getOrder(userId, orderId).andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void cancel_leavesTheCartAsItIs() throws Exception {
        Long userId = registerCustomer("sara@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);
        putInCart(userId, productId, 2);
        String orderId = placeOrderId(userId, ORDER_WITH_NEW_ADDRESS);

        cancelOrder(userId, orderId).andExpect(status().isOk());

        // The customer can place the same cart again without adding the products again
        getCart(userId)
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].product.id").value(productId))
                .andExpect(jsonPath("$.items[0].quantity").value(2));
    }

    // ---------- confirm ----------

    @Test
    void confirm_removesOnlyTheOrderedProductsFromTheCart() throws Exception {
        Long userId = registerCustomer("sara@example.com");
        Long orderedId = createProduct("Seamaster", "Omega", 5);
        Long addedLaterId = createProduct("Speedmaster", "Omega", 5);
        putInCart(userId, orderedId, 2);
        String orderId = placeOrderId(userId, ORDER_WITH_NEW_ADDRESS);

        // Added during the cancel window, so it is not in the order
        putInCart(userId, addedLaterId, 1);

        confirmOrder(userId, orderId).andExpect(status().isOk());

        getCart(userId)
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].product.id").value(addedLaterId))
                .andExpect(jsonPath("$.items[0].quantity").value(1));
    }

    @Test
    void confirm_confirmsTheOrder_andACancelAfterItIsRefused() throws Exception {
        Long userId = registerCustomer("sara@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);
        putInCart(userId, productId, 2);
        String orderId = placeOrderId(userId, ORDER_WITH_NEW_ADDRESS);

        confirmOrder(userId, orderId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orderId))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.cancelledBy").value(nullValue()));

        // Still inside the 10 seconds, but the order is not PENDING anymore
        cancelOrder(userId, orderId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("INVALID_STATUS_TRANSITION"));

        assertThat(stockOf(productId)).isEqualTo(3);
        getOrder(userId, orderId).andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    void cancelAndConfirm_atTheSameMoment_onlyOneWins_andTheStockMatchesTheWinner() throws Exception {
        Long userId = registerCustomer("sara@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);
        putInCart(userId, productId, 2);
        String orderId = placeOrderId(userId, ORDER_WITH_NEW_ADDRESS);

        // Both requests wait at the latch, then go at the same moment
        var start = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);

        Future<Integer> cancel = executor.submit(() -> {
            start.await();
            return cancelOrder(userId, orderId).andReturn().getResponse().getStatus();
        });
        Future<Integer> confirm = executor.submit(() -> {
            start.await();
            return confirmOrder(userId, orderId).andReturn().getResponse().getStatus();
        });

        start.countDown();

        int cancelStatus = cancel.get(30, TimeUnit.SECONDS);
        int confirmStatus = confirm.get(30, TimeUnit.SECONDS);
        executor.shutdown();

        assertThat(List.of(cancelStatus, confirmStatus)).containsExactlyInAnyOrder(200, 409);

        // The stock is given back only if the cancel won
        if (cancelStatus == 200) {
            getOrder(userId, orderId).andExpect(jsonPath("$.status").value("CANCELLED"));
            assertThat(stockOf(productId)).isEqualTo(5);
        } else {
            getOrder(userId, orderId).andExpect(jsonPath("$.status").value("CONFIRMED"));
            assertThat(stockOf(productId)).isEqualTo(3);
        }
    }

    // ---------- auto-confirm ----------

    @Test
    void autoConfirm_confirmsAnOrderAfterItsWindow_andLeavesANewOrderPending() throws Exception {
        Long saraId = registerCustomer("sara@example.com");
        Long omarId = registerCustomer("omar@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);

        // Sara's order is 11 seconds old, Omar's order is new
        putInCart(saraId, productId, 1);
        String oldOrderId = placeOrderId(saraId, ORDER_WITH_NEW_ADDRESS);
        makeOrdersOlder(11);

        putInCart(omarId, productId, 1);
        String newOrderId = placeOrderId(omarId, ORDER_WITH_NEW_ADDRESS);

        autoConfirmOrdersJob.autoConfirmOrders();

        getOrder(saraId, oldOrderId).andExpect(jsonPath("$.status").value("CONFIRMED"));
        getOrder(omarId, newOrderId).andExpect(jsonPath("$.status").value("PENDING"));

        // Confirming takes no stock and gives none back
        assertThat(stockOf(productId)).isEqualTo(3);
    }

    @Test
    void autoConfirm_removesTheOrderedProductFromTheCart_andKeepsTheCartOfAPendingOrder() throws Exception {
        Long saraId = registerCustomer("sara@example.com");
        Long omarId = registerCustomer("omar@example.com");
        Long productId = createProduct("Seamaster", "Omega", 5);

        putInCart(saraId, productId, 1);
        placeOrderId(saraId, ORDER_WITH_NEW_ADDRESS);
        makeOrdersOlder(11);

        putInCart(omarId, productId, 1);
        placeOrderId(omarId, ORDER_WITH_NEW_ADDRESS);

        autoConfirmOrdersJob.autoConfirmOrders();

        // Sara's order was confirmed, so its product left her cart; Omar's order is still PENDING
        getCart(saraId).andExpect(jsonPath("$.items", hasSize(0)));
        getCart(omarId).andExpect(jsonPath("$.items", hasSize(1)));
    }

    // ---------- helpers ----------

    private static String orderWithAddressId(Long addressId){
        return """
                { "addressId": %d, "phone": "%s" }
                """.formatted(addressId, PHONE);
    }

    private ResultActions getOrder(Long userId, String orderId) throws Exception {
        return mockMvc.perform(get("/api/orders/{id}", orderId).cookie(loginAs(userId)));
    }

    private ResultActions listAddresses(Long userId) throws Exception {
        return mockMvc.perform(get("/api/addresses").cookie(loginAs(userId)));
    }

    private ResultActions getProfile(Long userId) throws Exception {
        return mockMvc.perform(get("/api/profile").cookie(loginAs(userId)));
    }
}
