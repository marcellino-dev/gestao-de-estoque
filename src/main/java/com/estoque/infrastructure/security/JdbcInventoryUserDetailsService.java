package com.estoque.infrastructure.security;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class JdbcInventoryUserDetailsService implements UserDetailsService {

    private final JdbcTemplate jdbcTemplate;

    public JdbcInventoryUserDetailsService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        List<UserDetails> matches = jdbcTemplate.query(
                """
                        SELECT username, password_hash, role, enabled
                        FROM app_users
                        WHERE username = ?
                        """,
                (resultSet, rowNumber) -> User.withUsername(resultSet.getString("username"))
                        .password(resultSet.getString("password_hash"))
                        .disabled(!resultSet.getBoolean("enabled"))
                        .authorities(new SimpleGrantedAuthority(
                                "ROLE_" + resultSet.getString("role")))
                        .build(),
                username);
        if (matches.isEmpty()) {
            throw new UsernameNotFoundException("Usuário ou senha inválidos");
        }
        return matches.getFirst();
    }
}
