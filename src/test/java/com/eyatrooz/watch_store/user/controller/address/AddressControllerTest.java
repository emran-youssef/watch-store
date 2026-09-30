package com.eyatrooz.watch_store.user.controller.address;

import com.eyatrooz.watch_store.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AddressControllerTest extends IntegrationTest {

    private static final String FULL_ADDRESS = """
            { "city": "Amman", "street": "Mecca Street", "buildingNumber": "12B", "notes": "Third floor" }
            """;

    private static final String MINIMAL_ADDRESS = """
            { "city": "Irbid", "street": "University Street" }
            """;

    private static final String NOT_FOUND_MESSAGE = "Couldn't find this address";

    // ---------- create ----------

    @Test
    void create_fullAddress() throws Exception {
        Long userId = registerUser("sara@example.com");

        createAddress(userId, FULL_ADDRESS)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.city").value("Amman"))
                .andExpect(jsonPath("$.street").value("Mecca Street"))
                .andExpect(jsonPath("$.buildingNumber").value("12B"))
                .andExpect(jsonPath("$.notes").value("Third floor"));
    }

    @Test
    void create_withoutBuildingNumber() throws Exception {
        Long userId = registerUser("sara@example.com");

        createAddress(userId, MINIMAL_ADDRESS)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.city").value("Irbid"))
                .andExpect(jsonPath("$.buildingNumber", nullValue()))
                .andExpect(jsonPath("$.notes", nullValue()));
    }

    @Test
    void create_trimsAndStoresBlankOptionalsAsNull() throws Exception {
        Long userId = registerUser("sara@example.com");

        createAddress(userId, """
                { "city": "  Amman ", "street": " Mecca Street ", "buildingNumber": "   ", "notes": "" }
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.city").value("Amman"))
                .andExpect(jsonPath("$.street").value("Mecca Street"))
                .andExpect(jsonPath("$.buildingNumber", nullValue()))
                .andExpect(jsonPath("$.notes", nullValue()));
    }

    @Test
    void create_missingCityAndStreet_returnsFieldErrors() throws Exception {
        Long userId = registerUser("sara@example.com");

        createAddress(userId, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors", hasSize(2)))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("city")))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("street")));
    }

    @Test
    void create_tooLongBuildingNumber_returns400() throws Exception {
        Long userId = registerUser("sara@example.com");

        createAddress(userId, """
                { "city": "Amman", "street": "Mecca Street", "buildingNumber": "%s" }
                """.formatted("1".repeat(21)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("buildingNumber"));
    }

    @Test
    void create_unknownUser_returns404() throws Exception {
        createAddress(9999L, FULL_ADDRESS)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("NOT_FOUND"));
    }

    // ---------- list ----------

    @Test
    void list_returnsOnlyTheUsersAddresses_oldestFirst() throws Exception {
        Long sara = registerUser("sara@example.com");
        Long omar = registerUser("omar@example.com");
        createAddress(sara, FULL_ADDRESS);
        createAddress(omar, FULL_ADDRESS);
        createAddress(sara, MINIMAL_ADDRESS);

        listAddresses(sara)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].city").value("Amman"))
                .andExpect(jsonPath("$[1].city").value("Irbid"));
    }

    @Test
    void list_noAddresses_returnsEmptyArray() throws Exception {
        Long userId = registerUser("sara@example.com");

        listAddresses(userId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void list_missingUserId_returns400() throws Exception {
        mockMvc.perform(get("/api/addresses"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("VALIDATION_FAILED"));
    }

    // ---------- get ----------

    @Test
    void get_ownAddress() throws Exception {
        Long userId = registerUser("sara@example.com");
        Long addressId = createAddressId(userId, FULL_ADDRESS);

        getAddress(userId, addressId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(addressId))
                .andExpect(jsonPath("$.city").value("Amman"));
    }

    @Test
    void get_missingAddress_returns404() throws Exception {
        Long userId = registerUser("sara@example.com");

        getAddress(userId, 9999L)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("NOT_FOUND"))
                .andExpect(jsonPath("$.message").value(NOT_FOUND_MESSAGE));
    }

    @Test
    void get_otherUsersAddress_returns404() throws Exception {
        Long sara = registerUser("sara@example.com");
        Long omar = registerUser("omar@example.com");
        Long addressId = createAddressId(sara, FULL_ADDRESS);

        getAddress(omar, addressId)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(NOT_FOUND_MESSAGE));
    }

    @Test
    void get_nonNumericId_returns400() throws Exception {
        mockMvc.perform(get("/api/addresses/abc").param("userId", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("VALIDATION_FAILED"));
    }

    @Test
    void notFoundError_hasErrorResponseShape() throws Exception {
        Long userId = registerUser("sara@example.com");

        getAddress(userId, 9999L)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("NOT_FOUND"))
                .andExpect(jsonPath("$.message").value(NOT_FOUND_MESSAGE))
                .andExpect(jsonPath("$.fieldErrors", hasSize(0)))
                .andExpect(jsonPath("$.path").value("/api/addresses/9999"))
                .andExpect(jsonPath("$.timestamp").isString());
    }

    // ---------- update ----------

    @Test
    void update_oneField_keepsTheOthers() throws Exception {
        Long userId = registerUser("sara@example.com");
        Long addressId = createAddressId(userId, FULL_ADDRESS);

        updateAddress(userId, addressId, """
                { "city": " Zarqa " }
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city").value("Zarqa"))
                .andExpect(jsonPath("$.street").value("Mecca Street"))
                .andExpect(jsonPath("$.buildingNumber").value("12B"))
                .andExpect(jsonPath("$.notes").value("Third floor"));

        getAddress(userId, addressId).andExpect(jsonPath("$.city").value("Zarqa"));
    }

    @Test
    void update_allFields() throws Exception {
        Long userId = registerUser("sara@example.com");
        Long addressId = createAddressId(userId, MINIMAL_ADDRESS);

        updateAddress(userId, addressId, FULL_ADDRESS)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city").value("Amman"))
                .andExpect(jsonPath("$.street").value("Mecca Street"))
                .andExpect(jsonPath("$.buildingNumber").value("12B"))
                .andExpect(jsonPath("$.notes").value("Third floor"));
    }

    @Test
    void update_emptyOptionalFields_clearThem() throws Exception {
        Long userId = registerUser("sara@example.com");
        Long addressId = createAddressId(userId, FULL_ADDRESS);

        updateAddress(userId, addressId, """
                { "buildingNumber": "", "notes": "   " }
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.buildingNumber", nullValue()))
                .andExpect(jsonPath("$.notes", nullValue()))
                .andExpect(jsonPath("$.city").value("Amman"));
    }

    @Test
    void update_blankCityOrStreet_isRejected() throws Exception {
        Long userId = registerUser("sara@example.com");
        Long addressId = createAddressId(userId, FULL_ADDRESS);

        updateAddress(userId, addressId, """
                { "city": "  ", "street": "" }
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("city")))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("street")));

        getAddress(userId, addressId).andExpect(jsonPath("$.city").value("Amman"));
    }

    @Test
    void update_otherUsersAddress_returns404_andLeavesItUnchanged() throws Exception {
        Long sara = registerUser("sara@example.com");
        Long omar = registerUser("omar@example.com");
        Long addressId = createAddressId(sara, FULL_ADDRESS);

        updateAddress(omar, addressId, """
                { "city": "Zarqa" }
                """)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(NOT_FOUND_MESSAGE));

        getAddress(sara, addressId).andExpect(jsonPath("$.city").value("Amman"));
    }

    // ---------- delete ----------

    @Test
    void delete_ownAddress_returns204_andRemovesIt() throws Exception {
        Long userId = registerUser("sara@example.com");
        Long addressId = createAddressId(userId, FULL_ADDRESS);

        deleteAddress(userId, addressId)
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        getAddress(userId, addressId).andExpect(status().isNotFound());
        listAddresses(userId).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void delete_otherUsersAddress_returns404_andKeepsIt() throws Exception {
        Long sara = registerUser("sara@example.com");
        Long omar = registerUser("omar@example.com");
        Long addressId = createAddressId(sara, FULL_ADDRESS);

        deleteAddress(omar, addressId)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(NOT_FOUND_MESSAGE));

        getAddress(sara, addressId).andExpect(status().isOk());
    }

    @Test
    void delete_missingAddress_returns404() throws Exception {
        Long userId = registerUser("sara@example.com");

        deleteAddress(userId, 9999L)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("NOT_FOUND"));
    }

    private ResultActions createAddress(Long userId, String body) throws Exception {
        return mockMvc.perform(post("/api/addresses").param("userId", userId.toString())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private Long createAddressId(Long userId, String body) throws Exception {
        String response = createAddress(userId, body)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        return idFrom(response);
    }

    private ResultActions listAddresses(Long userId) throws Exception {
        return mockMvc.perform(get("/api/addresses").param("userId", userId.toString()));
    }

    private ResultActions getAddress(Long userId, Long addressId) throws Exception {
        return mockMvc.perform(get("/api/addresses/{id}", addressId).param("userId", userId.toString()));
    }

    private ResultActions updateAddress(Long userId, Long addressId, String body) throws Exception {
        return mockMvc.perform(patch("/api/addresses/{id}", addressId).param("userId", userId.toString())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions deleteAddress(Long userId, Long addressId) throws Exception {
        return mockMvc.perform(delete("/api/addresses/{id}", addressId).param("userId", userId.toString()));
    }
}
