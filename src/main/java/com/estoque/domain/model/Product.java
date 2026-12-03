package com.estoque.domain.model;

import java.util.Objects;
import java.util.UUID;

public record Product(
        UUID id,
        Sku sku,
        String name,
        String category,
        UnitOfMeasure unit,
        Quantity minimumStock,
        boolean active) {

    public Product {
        Objects.requireNonNull(id, "Identificador do produto não pode ser nulo");
        Objects.requireNonNull(sku, "SKU não pode ser nulo");
        name = requireText(name, "Nome do produto");
        category = requireText(category, "Categoria do produto");
        Objects.requireNonNull(unit, "Unidade de medida não pode ser nula");
        Objects.requireNonNull(minimumStock, "Estoque mínimo não pode ser nulo");
        minimumStock.validateFor(unit);
    }

    public static Product create(
            Sku sku,
            String name,
            String category,
            UnitOfMeasure unit,
            Quantity minimumStock) {
        return new Product(UUID.randomUUID(), sku, name, category, unit, minimumStock, true);
    }

    public Product deactivate() {
        return new Product(id, sku, name, category, unit, minimumStock, false);
    }

    public Product activate() {
        return new Product(id, sku, name, category, unit, minimumStock, true);
    }

    public Product updateDetails(
            String newName,
            String newCategory,
            Quantity newMinimumStock) {
        return new Product(id, sku, newName, newCategory, unit, newMinimumStock, active);
    }

    public boolean isBelowMinimum(Quantity availableQuantity) {
        return availableQuantity.isLessThan(minimumStock);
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
