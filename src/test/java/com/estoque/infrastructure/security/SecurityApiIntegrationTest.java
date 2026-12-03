package com.estoque.infrastructure.security;

import com.estoque.adapters.in.rest.AuthController.LoginRequest;
import com.estoque.adapters.in.rest.AuthController.TokenResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.List;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class SecurityApiIntegrationTest {

    private static final String TEST_JWT_SECRET = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";

    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:17-alpine")
                    .withDatabaseName("estoque_security_it")
                    .withUsername("estoque")
                    .withPassword("estoque");

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("security.jwt.secret", () -> TEST_JWT_SECRET);
        registry.add("security.seed.admin.username", () -> "admin");
        registry.add("security.seed.admin.password", () -> "admin-password");
        registry.add("security.seed.operator.username", () -> "operator");
        registry.add("security.seed.operator.password", () -> "operator-password");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void deveRetornar401SemToken() throws Exception {
        mockMvc.perform(get("/api/v1/inventory/value"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
    }

    @Test
    void deveRetornar403QuandoOperadorTentarCadastrarProduto() throws Exception {
        String token = login("operator", "operator-password").accessToken();

        mockMvc.perform(post("/api/v1/products")
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "sku": "SKU-1",
                                  "name": "Café",
                                  "category": "Mercearia",
                                  "unit": "PACKAGE",
                                  "minimumStock": 5
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value("Acesso negado"));
    }

    @Test
    void devePermitirConsultasAoOperador() throws Exception {
        String token = login("operator", "operator-password").accessToken();

        mockMvc.perform(get("/api/v1/inventory/value")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void deveRetornar403ParaPapelSemPermissaoDeScanner() throws Exception {
        String token = tokenWithRole("AUDITOR");

        mockMvc.perform(get("/api/v1/products/scan")
                        .param("codigo", "SKU-1")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value("Acesso negado"));
    }

    @Test
    void devePermitirCadastroAoAdministrador() throws Exception {
        String token = login("admin", "admin-password").accessToken();

        mockMvc.perform(post("/api/v1/products")
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "sku": "SKU-ADMIN",
                                  "name": "Café",
                                  "category": "Mercearia",
                                  "unit": "PACKAGE",
                                  "minimumStock": 5
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sku").value("SKU-ADMIN"));
    }

    @Test
    void deveRejeitarTokenInvalidoEExpirado() throws Exception {
        mockMvc.perform(get("/api/v1/inventory/value")
                        .header("Authorization", "Bearer token-invalido"))
                .andExpect(status().isUnauthorized());

        Instant issuedAt = Instant.now().minusSeconds(120);
        JwtClaimsSet expiredClaims = JwtClaimsSet.builder()
                .issuer("estoque-api")
                .issuedAt(issuedAt)
                .expiresAt(issuedAt.plusSeconds(30))
                .subject("admin")
                .claim("roles", List.of("ADMIN"))
                .build();
        String expiredToken = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(),
                expiredClaims)).getTokenValue();

        mockMvc.perform(get("/api/v1/inventory/value")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveRetornar401ParaCredenciaisInvalidas() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("admin", "senha-incorreta"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Autenticação inválida"));
    }

    @Test
    void devePersistirSenhasComoHashBcryptNoSeedDev() {
        String encodedPassword = jdbcTemplate.queryForObject(
                "SELECT password_hash FROM app_users WHERE username = ?",
                String.class,
                "admin");

        assertNotEquals("admin-password", encodedPassword);
        assertTrue(passwordEncoder.matches("admin-password", encodedPassword));
    }

    private TokenResponse login(String username, String password) throws Exception {
        String response = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(username, password))))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readValue(response, TokenResponse.class);
    }

    private String tokenWithRole(String role) {
        Instant issuedAt = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("estoque-api")
                .issuedAt(issuedAt)
                .expiresAt(issuedAt.plusSeconds(300))
                .subject("test-user")
                .claim("roles", List.of(role))
                .build();
        return jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(),
                claims)).getTokenValue();
    }
}
