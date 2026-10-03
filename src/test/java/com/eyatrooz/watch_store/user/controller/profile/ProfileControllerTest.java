package com.eyatrooz.watch_store.user.controller.profile;

import com.eyatrooz.watch_store.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProfileControllerTest extends IntegrationTest {

    private static final String PROFILE_BODY = """
            { "firstName": "Sara", "lastName": "Haddad", "phone": "0791234567" }
            """;

    // ---------- create ----------

    @Test
    void create_returnsProfile() throws Exception {
        Long userId = registerUser("sara@example.com");

        createProfile(userId, """
                { "firstName": "  Sara ", "lastName": " Haddad ", "phone": "+962791234567" }
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.firstName").value("Sara"))
                .andExpect(jsonPath("$.lastName").value("Haddad"))
                .andExpect(jsonPath("$.phone").value("+962791234567"))
                .andExpect(jsonPath("$.profileImageUrl", nullValue()));
    }

    @Test
    void create_missingFields_returnsFieldErrors() throws Exception {
        Long userId = registerUser("sara@example.com");

        createProfile(userId, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors", hasSize(3)))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("firstName")))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("lastName")))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("phone")));
    }

    @Test
    void create_invalidPhones_areRejected() throws Exception {
        Long userId = registerUser("sara@example.com");
        // landline, wrong operator digit, too short, spaces, wrong country code
        String[] invalid = {"065123456", "0761234567", "079123456", "079 123 4567", "+962691234567"};

        for (String phone : invalid) {
            createProfile(userId, """
                    { "firstName": "Sara", "lastName": "Haddad", "phone": "%s" }
                    """.formatted(phone))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors", hasSize(1)))
                    .andExpect(jsonPath("$.fieldErrors[0].field").value("phone"));
        }
    }

    @Test
    void create_secondTime_returns409() throws Exception {
        Long userId = registerUser("sara@example.com");
        createProfile(userId, PROFILE_BODY).andExpect(status().isCreated());

        createProfile(userId, PROFILE_BODY)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("PROFILE_ALREADY_EXISTS"));
    }

    @Test
    void create_samePhoneForTwoUsers_isAllowed() throws Exception {
        Long sara = registerUser("sara@example.com");
        Long omar = registerUser("omar@example.com");

        createProfile(sara, PROFILE_BODY).andExpect(status().isCreated());
        createProfile(omar, PROFILE_BODY).andExpect(status().isCreated());
    }

    @Test
    void create_unknownUser_returns404() throws Exception {
        createProfile(9999L, PROFILE_BODY)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("NOT_FOUND"));
    }

    // ---------- get ----------

    @Test
    void get_beforeCreate_returns404() throws Exception {
        Long userId = registerUser("sara@example.com");

        getProfile(userId)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("NOT_FOUND"));
    }

    @Test
    void get_afterCreate_returnsProfile() throws Exception {
        Long userId = registerUser("sara@example.com");
        createProfile(userId, PROFILE_BODY).andExpect(status().isCreated());

        getProfile(userId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Sara"))
                .andExpect(jsonPath("$.lastName").value("Haddad"))
                .andExpect(jsonPath("$.phone").value("0791234567"));
    }

    @Test
    void get_missingUserId_returns400() throws Exception {
        mockMvc.perform(get("/api/profile"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("VALIDATION_FAILED"));
    }

    // ---------- update ----------

    @Test
    void update_beforeCreate_returns404() throws Exception {
        Long userId = registerUser("sara@example.com");

        updateProfile(userId, """
                { "firstName": "Lina" }
                """)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("NOT_FOUND"));
    }

    @Test
    void update_oneField_keepsTheOthers() throws Exception {
        Long userId = registerUser("sara@example.com");
        createProfile(userId, PROFILE_BODY).andExpect(status().isCreated());

        updateProfile(userId, """
                { "firstName": " Lina " }
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Lina"))
                .andExpect(jsonPath("$.lastName").value("Haddad"))
                .andExpect(jsonPath("$.phone").value("0791234567"));

        getProfile(userId).andExpect(jsonPath("$.firstName").value("Lina"));
    }

    @Test
    void update_phone() throws Exception {
        Long userId = registerUser("sara@example.com");
        createProfile(userId, PROFILE_BODY).andExpect(status().isCreated());

        updateProfile(userId, """
                { "phone": "0781234567" }
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value("0781234567"));

        getProfile(userId).andExpect(jsonPath("$.phone").value("0781234567"));
    }

    @Test
    void update_emptyBody_changesNothing() throws Exception {
        Long userId = registerUser("sara@example.com");
        createProfile(userId, PROFILE_BODY).andExpect(status().isCreated());

        updateProfile(userId, "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Sara"))
                .andExpect(jsonPath("$.lastName").value("Haddad"))
                .andExpect(jsonPath("$.phone").value("0791234567"));
    }

    @Test
    void update_blankOrInvalidFields_areRejected() throws Exception {
        Long userId = registerUser("sara@example.com");
        createProfile(userId, PROFILE_BODY).andExpect(status().isCreated());

        updateProfile(userId, """
                { "firstName": "  ", "lastName": "", "phone": "12345" }
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("firstName")))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("lastName")))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("phone")));

        getProfile(userId).andExpect(jsonPath("$.firstName").value("Sara"));
    }

    // ---------- profile image ----------

    // Needs MinIO running (docker compose up -d): the upload really goes to the bucket
    @Test
    void updateImage_setsProfileImageUrl() throws Exception {
        Long userId = registerUser("sara@example.com");
        createProfile(userId, PROFILE_BODY);

        var file = new MockMultipartFile("file", "me.jpg", "image/jpeg", new byte[]{1, 2, 3});

        mockMvc.perform(multipart(HttpMethod.PUT, "/api/profile/image").file(file).param("userId", userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileImageUrl", startsWith("http://localhost:9000/watch-store-images/profiles/" + userId + "/")));

        getProfile(userId)
                .andExpect(jsonPath("$.profileImageUrl", startsWith("http://localhost:9000/watch-store-images/profiles/" + userId + "/")));
    }

    private ResultActions createProfile(Long userId, String body) throws Exception {
        return mockMvc.perform(post("/api/profile").param("userId", userId.toString())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions getProfile(Long userId) throws Exception {
        return mockMvc.perform(get("/api/profile")
                .param("userId", userId.toString()));
    }

    private ResultActions updateProfile(Long userId, String body) throws Exception {
        return mockMvc.perform(patch("/api/profile").param("userId", userId.toString())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
