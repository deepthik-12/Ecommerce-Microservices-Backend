package com.ecommerce.user;

import com.ecommerce.user.dto.ForgotPasswordRequest;
import com.ecommerce.user.dto.LoginRequest;
import com.ecommerce.user.dto.RegisterRequest;
import com.ecommerce.user.dto.ResetPasswordRequest;
import com.ecommerce.user.dto.UpdateProfileRequest;
import com.ecommerce.user.entity.PasswordResetToken;
import com.ecommerce.user.entity.Role;
import com.ecommerce.user.entity.User;
import com.ecommerce.user.repository.PasswordResetTokenRepository;
import com.ecommerce.user.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserServiceIntegrationTest {

    private static final String TEST_SECRET = createSecret();

    @DynamicPropertySource
    static void dynamicProps(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", () -> TEST_SECRET);
    }

    private static String createSecret() {
        byte[] bytes = new byte[48];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper mapper;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordResetTokenRepository tokenRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @BeforeEach
    void clearDb() {
        tokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void registerLoginProfileAndRbacFlow() throws Exception {
        RegisterRequest reg = new RegisterRequest();
        reg.setName("Alice Sharma");
        reg.setEmail("alice@example.com");
        reg.setPassword("StrongPass#123");
        reg.setPhone("9876543210");
        reg.setAddress("221B Market Road");

        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(reg)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.data.user.role").value("ROLE_USER"))
            .andReturn();

        JsonNode json = mapper.readTree(regRes.getResponse().getContentAsString());
        String userToken = json.path("data").path("accessToken").asText();
        long userId = json.path("data").path("user").path("id").asLong();

        // Duplicate rejected
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(reg)))
            .andExpect(status().isConflict());

        // Missing token rejected
        mockMvc.perform(get("/api/v1/users/me")).andExpect(status().isUnauthorized());

        // Self read & update
        mockMvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer " + userToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.email").value("alice@example.com"));

        UpdateProfileRequest upd = new UpdateProfileRequest();
        upd.setName("Alice Verma");
        upd.setPhone("9998887776");
        upd.setAddress("New Address");
        mockMvc.perform(put("/api/v1/users/me")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(upd)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.name").value("Alice Verma"));

        // Non-admin blocked from listing users or viewing another user
        mockMvc.perform(get("/api/v1/users").header("Authorization", "Bearer " + userToken))
            .andExpect(status().isForbidden());

        User bob = userRepository.save(new User("Bob", "bob@example.com", passwordEncoder.encode("BobPass#123"), Role.ROLE_USER));
        mockMvc.perform(get("/api/v1/users/" + bob.getId()).header("Authorization", "Bearer " + userToken))
            .andExpect(status().isForbidden());

        // Admin access
        userRepository.save(new User("Admin", "admin@example.com", passwordEncoder.encode("AdminPass#123"), Role.ROLE_ADMIN));
        LoginRequest adminLogin = new LoginRequest();
        adminLogin.setEmail("admin@example.com");
        adminLogin.setPassword("AdminPass#123");
        MvcResult adminRes = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(adminLogin)))
            .andExpect(status().isOk())
            .andReturn();
        String adminToken = mapper.readTree(adminRes.getResponse().getContentAsString()).path("data").path("accessToken").asText();

        mockMvc.perform(get("/api/v1/users").header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data", hasSize(3)));

        mockMvc.perform(patch("/api/v1/users/" + userId + "/role")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"ROLE_ADMIN\"}"))
            .andExpect(status().isOk());

        assertEquals(Role.ROLE_ADMIN, userRepository.findById(userId).orElseThrow().getRole());
    }

    @Test
    void passwordResetSingleUseAndExpiry() throws Exception {
        userRepository.save(new User("Carol", "carol@example.com", passwordEncoder.encode("OldPass#123"), Role.ROLE_USER));

        ForgotPasswordRequest forgot = new ForgotPasswordRequest();
        forgot.setEmail("carol@example.com");
        MvcResult res = mockMvc.perform(post("/api/v1/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(forgot)))
            .andExpect(status().isOk())
            .andReturn();

        String rawToken = mapper.readTree(res.getResponse().getContentAsString()).path("data").path("resetToken").asText();
        assertNotNull(rawToken);

        ResetPasswordRequest reset = new ResetPasswordRequest();
        reset.setToken(rawToken);
        reset.setNewPassword("NewPass#456");

        mockMvc.perform(post("/api/v1/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(reset)))
            .andExpect(status().isOk());

        // Single-use check
        mockMvc.perform(post("/api/v1/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(reset)))
            .andExpect(status().isBadRequest());

        // Expiry check
        MvcResult res2 = mockMvc.perform(post("/api/v1/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(forgot)))
            .andExpect(status().isOk())
            .andReturn();
        String expiredRaw = mapper.readTree(res2.getResponse().getContentAsString()).path("data").path("resetToken").asText();
        PasswordResetToken saved = tokenRepository.findAll().stream().filter(t -> !t.isUsed()).findFirst().orElseThrow();
        saved.setExpiryDate(Instant.now().minus(2, ChronoUnit.MINUTES));
        tokenRepository.save(saved);

        ResetPasswordRequest expiredReq = new ResetPasswordRequest();
        expiredReq.setToken(expiredRaw);
        expiredReq.setNewPassword("ThirdPass#789");
        mockMvc.perform(post("/api/v1/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(expiredReq)))
            .andExpect(status().isBadRequest());
    }
}
