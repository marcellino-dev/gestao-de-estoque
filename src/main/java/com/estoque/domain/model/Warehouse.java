package com.estoque.domain.model;

import java.util.Objects;
import java.util.UUID;

public record Warehouse(UUID id, String name, String location) {

    public Warehouse {
        Objects.requireNonNull(id, "Identificador do depósito não pode ser nulo");
        name = requireText(name, "Nome do depósito");
        location = requireText(location, "Localização do depósito");
    }

    public static Warehouse create(String name, String location) {
        return new Warehouse(UUID.randomUUID(), name, location);
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field + " não pode ser nulo");
        String normalized = value.strip();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException(field + " não pode ser vazio");
        }
        return normalized;
    }
}
