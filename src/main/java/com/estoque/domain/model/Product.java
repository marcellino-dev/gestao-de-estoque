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
        boolean active,
        CodigoBarras codigoBarras) {

    public Product(
            UUID id,
            Sku sku,
            String name,
            String category,
            UnitOfMeasure unit,
            Quantity minimumStock,
            boolean active) {
        this(id, sku, name, category, unit, minimumStock, active, null);
    }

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
        return create(sku, name, category, unit, minimumStock, null);
    }

    public static Product create(
            Sku sku,
            String name,
            String category,
            UnitOfMeasure unit,
            Quantity minimumStock,
            CodigoBarras codigoBarras) {
        return new Product(
                UUID.randomUUID(), sku, name, category, unit, minimumStock, true, codigoBarras);
    }

    public Product deactivate() {
        return new Product(id, sku, name, category, unit, minimumStock, false, codigoBarras);
    }

    public Product activate() {
        return new Product(id, sku, name, category, unit, minimumStock, true, codigoBarras);
    }

    public Product updateDetails(
            String newName,
            String newCategory,
            Quantity newMinimumStock) {
        return updateDetails(newName, newCategory, newMinimumStock, codigoBarras);
    }

    public Product updateDetails(
            String newName,
            String newCategory,
            Quantity newMinimumStock,
            CodigoBarras newCodigoBarras) {
        return new Product(id, sku, newName, newCategory, unit, newMinimumStock, active, newCodigoBarras);
    }

    public Product definirCodigoBarras(CodigoBarras newCodigoBarras) {
        return new Product(id, sku, name, category, unit, minimumStock, active,
                Objects.requireNonNull(newCodigoBarras, "Código de barras não pode ser nulo"));
    }

    public Product removerCodigoBarras() {
        return new Product(id, sku, name, category, unit, minimumStock, active, null);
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
