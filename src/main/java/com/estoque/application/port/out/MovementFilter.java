package com.estoque.application.port.out;

import com.estoque.domain.model.Sku;
import com.estoque.domain.model.StockMovement;

import java.time.Instant;
import java.util.UUID;

public record MovementFilter(
        Sku sku,
        UUID warehouseId,
        StockMovement.Type type,
        Instant occurredFrom,
        Instant occurredTo,
        boolean oldestFirst) {

    public MovementFilter(
            Sku sku,
            UUID warehouseId,
            StockMovement.Type type,
            Instant occurredFrom,
            Instant occurredTo) {
        this(sku, warehouseId, type, occurredFrom, occurredTo, false);
    }

    public MovementFilter {
        if (occurredFrom != null && occurredTo != null && occurredFrom.isAfter(occurredTo)) {
            throw new IllegalArgumentException("Data inicial deve ser anterior à data final");
        }
    }
}
