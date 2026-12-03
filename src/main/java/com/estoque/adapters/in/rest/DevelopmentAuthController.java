package com.estoque.adapters.in.rest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("dev")
@RequestMapping("/api/v1/auth")
public class DevelopmentAuthController {

    private final TestCredentials credentials;

    public DevelopmentAuthController(
            @Value("${security.seed.admin.username}") String adminUsername,
            @Value("${security.seed.admin.password}") String adminPassword,
            @Value("${security.seed.operator.username}") String operatorUsername,
            @Value("${security.seed.operator.password}") String operatorPassword) {
        this.credentials = new TestCredentials(
                new Login(adminUsername, adminPassword),
                new Login(operatorUsername, operatorPassword));
    }

    @GetMapping("/test-credentials")
    public TestCredentials testCredentials() {
        return credentials;
    }

    public record TestCredentials(Login admin, Login operator) {
    }

    public record Login(String username, String password) {
    }
}
