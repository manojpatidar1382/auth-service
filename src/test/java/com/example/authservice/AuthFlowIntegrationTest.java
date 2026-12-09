package com.example.authservice;

import com.example.authservice.entity.User;
import com.example.authservice.repository.UserRepository;
import com.example.authservice.service.GeoLocationService;
import com.example.authservice.service.GeoLocationService.Country;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthFlowIntegrationTest {

    private static final String PASSWORD = "Secret@123";
    private static final AtomicInteger COUNTER = new AtomicInteger();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    // avoid calling the real location service from tests
    @MockitoBean
    private GeoLocationService geoLocationService;

    @BeforeEach
    void setUp() {
        given(geoLocationService.findCountry(any())).willReturn(Optional.of(new Country("IN", "India")));
    }

    @Test
    void signupRejectsInvalidInput() throws Exception {
        String body = """
                {"username":"short","email":"john@example.com","password":"password","userType":"Guest"}
                """;

        mockMvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.username").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists())
                .andExpect(jsonPath("$.fieldErrors.userType").exists());
    }

    @Test
    void signupIsBlockedForRestrictedCountry() throws Exception {
        given(geoLocationService.findCountry(any())).willReturn(Optional.of(new Country("IR", "Iran")));

        signup(newUsername(), "Standard User")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("Iran")));
    }

    @Test
    void passwordIsStoredAsBcryptHash() throws Exception {
        String username = newUsername();
        signup(username, "Standard User").andExpect(status().isCreated());

        User user = userRepository.findByUsername(username).orElseThrow();
        assertThat(user.getPassword()).isNotEqualTo(PASSWORD).startsWith("$2a$12$");
    }

    @Test
    void duplicateUsernameIsRejected() throws Exception {
        String username = newUsername();
        signup(username, "Standard User").andExpect(status().isCreated());
        signup(username, "Standard User").andExpect(status().isConflict());
    }

    @Test
    void loginRequiresVerifiedAccount() throws Exception {
        String username = newUsername();
        signup(username, "Standard User").andExpect(status().isCreated());

        login(username, PASSWORD).andExpect(status().isForbidden());
    }

    @Test
    void invalidLoginReturnsLoginFailed() throws Exception {
        String username = registerAndVerify("Standard User");

        login(username, "Wrong@123")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Login Failed"));

        login("unknown_user", PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Login Failed"));
    }

    @Test
    void standardUserFlow() throws Exception {
        String username = registerAndVerify("Standard User");
        String token = tokenFor(username);

        mockMvc.perform(get("/api/dashboard").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Welcome " + username));

        mockMvc.perform(get("/api/settings").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(username + " Logged Out"));

        // the same token must not work after logout
        mockMvc.perform(get("/api/dashboard").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/products").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void administratorCanAccessSettings() throws Exception {
        String username = registerAndVerify("Administrator");

        mockMvc.perform(get("/api/settings").header("Authorization", "Bearer " + tokenFor(username)))
                .andExpect(status().isOk());
    }

    @Test
    void securedEndpointsNeedToken() throws Exception {
        mockMvc.perform(get("/api/dashboard")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/products")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/dashboard").header("Authorization", "Bearer not.a.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void productCrud() throws Exception {
        String auth = "Bearer " + tokenFor(registerAndVerify("Standard User"));
        String product = """
                {"name":"Desk Lamp","category":"Lighting","price":1299.5,"quantity":7}
                """;

        String created = mockMvc.perform(post("/api/products").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content(product))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.price").value(1299.50))
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(created).get("id").asLong();

        mockMvc.perform(get("/api/products").header("Authorization", auth)
                        .param("category", "lighting").param("sort", "price,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Desk Lamp"));

        mockMvc.perform(put("/api/products/{id}", id).header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(product.replace("Desk Lamp", "LED Desk Lamp")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("LED Desk Lamp"));

        mockMvc.perform(delete("/api/products/{id}", id).header("Authorization", auth))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/products/{id}", id).header("Authorization", auth))
                .andExpect(status().isNotFound());
    }

    @Test
    void productValidationAndSortWhitelist() throws Exception {
        String auth = "Bearer " + tokenFor(registerAndVerify("Standard User"));

        mockMvc.perform(post("/api/products").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\",\"price\":-1,\"quantity\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.price").exists());

        mockMvc.perform(get("/api/products").header("Authorization", auth).param("sort", "password"))
                .andExpect(status().isBadRequest());
    }

    private String newUsername() {
        return "test_user_" + COUNTER.incrementAndGet();
    }

    private ResultActions signup(String username, String userType) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "username", username,
                "email", username + "@example.com",
                "password", PASSWORD,
                "userType", userType));
        return mockMvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private String registerAndVerify(String userType) throws Exception {
        String username = newUsername();
        String response = signup(username, userType)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String otp = objectMapper.readTree(response).get("otp").asText();

        mockMvc.perform(post("/api/auth/verify-otp").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"otp\":\"" + otp + "\"}"))
                .andExpect(status().isOk());
        return username;
    }

    private ResultActions login(String username, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"));
    }

    private String tokenFor(String username) throws Exception {
        String response = login(username, PASSWORD)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(response);
        return json.get("token").asText();
    }
}
