package com.eyatrooz.watch_store.support;

import com.eyatrooz.watch_store.common.security.TokenService;
import com.eyatrooz.watch_store.user.dto.auth.UserSummary;
import com.eyatrooz.watch_store.user.enums.Role;
import com.eyatrooz.watch_store.user.service.auth.RegisterCodeStore;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Locale;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class IntegrationTest {

    private static final Logger log = LoggerFactory.getLogger(IntegrationTest.class);

    // Owners aren't in the test database; admin endpoints only need the OWNER role in the token
    protected static final Long OWNER_ID = 1_000_000L;

    private static final List<String> TABLES = List.of("refresh_tokens", "order_items", "orders", "cart_items", "carts", "addresses", "profiles", "users", "product_images", "inventory", "products");

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @Autowired
    protected TokenService tokenService;

    @Autowired
    protected RegisterCodeStore registerCodeStore;

    // Labels each test's block in the logs
    @BeforeEach
    void logTestStart(TestInfo testInfo){
        log.info("===== START {} =====", testInfo.getDisplayName());
    }

    @BeforeEach
    void cleanDatabase(){

        jdbcTemplate.execute((ConnectionCallback<Void>) connection -> {
            try (var statement = connection.createStatement()){
                statement.execute("SET FOREIGN_KEY_CHECKS = 0");
                for (String table : TABLES)
                    statement.execute("TRUNCATE TABLE " + table);
                statement.execute("SET FOREIGN_KEY_CHECKS = 1");
            }
            return null;
        });
    }

    // Makes a register code for the email, like the "send code" endpoint does; tests send no email
    protected String codeFor(String email) {
        String code = "123456";
        registerCodeStore.saveCode(email.trim().toLowerCase(Locale.ROOT), code);
        return code;
    }

    // Registers a customer through the API and returns the new user's id
    protected Long registerUser(String email) throws Exception {
        String response = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "password": "Secret123!", "code": "%s" }
                                """.formatted(email, codeFor(email))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        // Register answers { user, expiresAt }
        return ((Number) JsonPath.read(response, "$.user.id")).longValue();
    }

    // The login cookie for a customer, made the same way login makes it
    protected Cookie loginAs(Long userId){
        return loginCookie(new UserSummary(userId, "user" + userId + "@gmail.com", Role.CUSTOMER));
    }

    // The login cookie for the store owner
    protected Cookie ownerCookie(){
        return loginCookie(new UserSummary(OWNER_ID, "owner@gmail.com", Role.OWNER));
    }

    protected Cookie loginCookie(UserSummary user){
        return new Cookie(TokenService.COOKIE_NAME, tokenService.createAccessToken(user).value());
    }

    // Creates a men's product through the admin API and returns its id
    protected Long createProduct(String name, String brand, int quantity) throws Exception {
        return createProduct(name, brand, "MALE", quantity);
    }

    // Creates a product of the given gender ("MALE" or "FEMALE") through the admin API and returns its id
    protected Long createProduct(String name, String brand, String gender, int quantity) throws Exception {
        String response = mockMvc.perform(post("/api/admin/products")
                        .cookie(ownerCookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productJson(name, brand, gender, quantity)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        return idFrom(response);
    }

    protected static String productJson(String name, String brand, int quantity){
        return productJson(name, brand, "MALE", quantity);
    }

    protected static String productJson(String name, String brand, String gender, int quantity){
        return """
                { "name": "%s", "brand": "%s", "price": "249.00", "gender": "%s", "movement": "QUARTZ",
                  "color": "Black", "caseSize": "40.0", "initialQuantity": %d }
                """.formatted(name, brand, gender, quantity);
    }

    protected static Long idFrom(String json){
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }
}
