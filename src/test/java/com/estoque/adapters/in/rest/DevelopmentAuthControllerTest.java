package com.estoque.adapters.in.rest;

import com.estoque.infrastructure.security.SecurityConfiguration;
import com.estoque.infrastructure.security.SecurityProblemHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = DevelopmentAuthController.class)
@AutoConfigureMockMvc
@Import({SecurityConfiguration.class, SecurityProblemHandler.class})
@ActiveProfiles("dev")
@TestPropertySource(properties = {
        "security.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "security.jwt.expiration-ms=3600000",
        "security.seed.admin.username=test-admin",
        "security.seed.admin.password=test-admin-password",
        "security.seed.operator.username=test-operator",
        "security.seed.operator.password=test-operator-password"
})
class DevelopmentAuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void disponibilizaCredenciaisDoAmbienteSomenteNoPerfilDev() throws Exception {
        mockMvc.perform(get("/api/v1/auth/test-credentials"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.admin.username").value("test-admin"))
                .andExpect(jsonPath("$.admin.password").value("test-admin-password"))
                .andExpect(jsonPath("$.operator.username").value("test-operator"))
                .andExpect(jsonPath("$.operator.password").value("test-operator-password"));
    }
}
