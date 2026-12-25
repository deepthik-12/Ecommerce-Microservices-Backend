package com.ecommerce.product;

import com.ecommerce.product.dto.CategoryRequest;
import com.ecommerce.product.dto.ProductRequest;
import com.ecommerce.product.repository.CategoryRepository;
import com.ecommerce.product.repository.ProductRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.crypto.SecretKey;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Date;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductServiceIntegrationTest {

    private static final byte[] SECRET_BYTES = randomKey();
    private static final String TEST_SECRET = Base64.getEncoder().encodeToString(SECRET_BYTES);
    private static final SecretKey KEY = Keys.hmacShaKeyFor(SECRET_BYTES);

    @DynamicPropertySource
    static void dynamicProps(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", () -> TEST_SECRET);
    }

    private static byte[] randomKey() {
        byte[] b = new byte[48];
        new SecureRandom().nextBytes(b);
        return b;
    }

    private String token(String email, String role) {
        Date now = new Date();
        return Jwts.builder()
            .subject(email).claim("userId", 1L).claim("role", role)
            .issuedAt(now).expiration(new Date(now.getTime() + 3_600_000L))
            .signWith(KEY, Jwts.SIG.HS256).compact();
    }

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper mapper;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductRepository productRepository;

    @BeforeEach
    void clearDb() {
        productRepository.deleteAll();
        categoryRepository.deleteAll();
    }

    @Test
    void categoryAndProductCrudSearchAndRbac() throws Exception {
        String admin = token("admin@example.com", "ROLE_ADMIN");
        String user = token("buyer@example.com", "ROLE_USER");

        CategoryRequest cat = new CategoryRequest();
        cat.setName("Electronics");
        cat.setDescription("Gadgets and computers");

        mockMvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(cat))).andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/categories").header("Authorization", "Bearer " + user)
                .contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(cat)))
            .andExpect(status().isForbidden());

        MvcResult catRes = mockMvc.perform(post("/api/v1/categories").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(cat)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.slug").value("electronics"))
            .andReturn();
        long catId = mapper.readTree(catRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        ProductRequest prod = new ProductRequest();
        prod.setName("Mechanical Keyboard Pro");
        prod.setDescription("Tactile wireless mechanical keyboard.");
        prod.setPrice(new BigDecimal("129.99"));
        prod.setCategoryId(catId);
        prod.setBrand("KeyMaster");
        prod.setStockQuantity(50);
        prod.setImageUrl("https://images.example.com/keyboard.jpg");

        MvcResult prodRes = mockMvc.perform(post("/api/v1/products").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(prod)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.categoryName").value("Electronics"))
            .andReturn();
        long prodId = mapper.readTree(prodRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(get("/api/v1/products")).andExpect(status().isOk()).andExpect(jsonPath("$.data.content", hasSize(1)));
        mockMvc.perform(get("/api/v1/products/" + prodId)).andExpect(status().isOk()).andExpect(jsonPath("$.data.brand").value("KeyMaster"));
        mockMvc.perform(get("/api/v1/products/category/" + catId)).andExpect(status().isOk()).andExpect(jsonPath("$.data.content", hasSize(1)));
        mockMvc.perform(get("/api/v1/products/search").param("keyword", "mechanical").param("minPrice", "100").param("maxPrice", "150"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.content", hasSize(1)));
        mockMvc.perform(get("/api/v1/products/search").param("minPrice", "200").param("maxPrice", "100"))
            .andExpect(status().isBadRequest());

        mockMvc.perform(delete("/api/v1/categories/" + catId).header("Authorization", "Bearer " + admin))
            .andExpect(status().isBadRequest());

        prod.setStockQuantity(35);
        mockMvc.perform(put("/api/v1/products/" + prodId).header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(prod)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.stockQuantity").value(35));

        mockMvc.perform(delete("/api/v1/products/" + prodId).header("Authorization", "Bearer " + admin))
            .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/products/" + prodId)).andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/v1/categories/" + catId).header("Authorization", "Bearer " + admin))
            .andExpect(status().isOk());
    }
}
