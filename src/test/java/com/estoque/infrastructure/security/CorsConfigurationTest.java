package com.estoque.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CorsConfigurationTest {

    @Test
    void allowsOnlyTheOriginPatternsProvidedByExternalConfiguration() {
        CorsConfigurationSource source = new SecurityConfiguration()
                .corsConfigurationSource("https://*.example.test,http://localhost:4201");
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/products");
        CorsConfiguration configuration = source.getCorsConfiguration(request);

        assertEquals("https://mobile.example.test",
                configuration.checkOrigin("https://mobile.example.test"));
        assertEquals("http://localhost:4201",
                configuration.checkOrigin("http://localhost:4201"));
        assertNull(configuration.checkOrigin("https://untrusted.example.org"));
    }
}
