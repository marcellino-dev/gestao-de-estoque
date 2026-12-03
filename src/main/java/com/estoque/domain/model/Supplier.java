package com.estoque.domain.model;

import java.util.Objects;
import java.util.UUID;

public record Supplier(UUID id, String name, Cnpj cnpj) {

    public Supplier {
        Objects.requireNonNull(id, "Identificador do fornecedor não pode ser nulo");
        Objects.requireNonNull(name, "Nome do fornecedor não pode ser nulo");
        name = name.strip();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Nome do fornecedor não pode ser vazio");
        }
    }

    public static Supplier create(String name, Cnpj cnpj) {
        return new Supplier(UUID.randomUUID(), name, Objects.requireNonNull(cnpj));
    }
}
