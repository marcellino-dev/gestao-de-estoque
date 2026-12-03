package com.estoque.infrastructure.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@Profile("dev")
public class DevelopmentUserSeedConfiguration {

    @Bean
    ApplicationRunner seedDevelopmentUsers(
            JdbcTemplate jdbcTemplate,
            PasswordEncoder passwordEncoder,
            @Value("${security.seed.admin.username}") String adminUsername,
            @Value("${security.seed.admin.password}") String adminPassword,
            @Value("${security.seed.operator.username}") String operatorUsername,
            @Value("${security.seed.operator.password}") String operatorPassword) {
        return arguments -> {
            if (adminUsername.equals(operatorUsername)) {
                throw new IllegalStateException("Os nomes de usuário ADMIN e OPERADOR devem ser distintos");
            }
            saveUser(jdbcTemplate, passwordEncoder, adminUsername, adminPassword, "ADMIN");
            saveUser(jdbcTemplate, passwordEncoder, operatorUsername, operatorPassword, "OPERADOR");
        };
    }

    private void saveUser(
            JdbcTemplate jdbcTemplate,
            PasswordEncoder passwordEncoder,
            String username,
            String password,
            String role) {
        if (username.isBlank() || password.isBlank()) {
            throw new IllegalStateException("Usuário e senha de seed devem ser informados");
        }
        jdbcTemplate.update(
                """
                        INSERT INTO app_users (username, password_hash, role, enabled)
                        VALUES (?, ?, ?, TRUE)
                        ON CONFLICT (username) DO UPDATE
                        SET password_hash = EXCLUDED.password_hash,
                            role = EXCLUDED.role,
                            enabled = TRUE
                        """,
                username,
                passwordEncoder.encode(password),
                role);
    }
}
