package com.estoque.domain.model;

import java.util.Objects;

public record ReplenishmentItem(Product product, Quantity currentStock, Quantity shortage) {

    public ReplenishmentItem {
        Objects.requireNonNull(product);
        Objects.requireNonNull(currentStock);
        Objects.requireNonNull(shortage);
        if (!shortage.isPositive()) {
            throw new IllegalArgumentException("Quantidade faltante deve ser positiva");
        }
    }
}
