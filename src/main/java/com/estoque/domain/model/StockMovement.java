package com.estoque.domain.model;

import com.estoque.domain.exception.InvalidMovementException;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class StockMovement {

    public enum Type {
        ENTRY,
        EXIT,
        ADJUSTMENT,
        TRANSFER
    }

    public enum AdjustmentDirection {
        INCREASE,
        DECREASE
    }

    private final UUID id;
    private final Type type;
    private final Sku sku;
    private final UUID sourceWarehouseId;
    private final UUID destinationWarehouseId;
    private final Quantity quantity;
    private final Instant occurredAt;
    private final String responsible;
    private final String reason;
    private final Money unitCost;
    private final AdjustmentDirection adjustmentDirection;

    private StockMovement(
            UUID id,
            Type type,
            Sku sku,
            UUID sourceWarehouseId,
            UUID destinationWarehouseId,
            Quantity quantity,
            Instant occurredAt,
            String responsible,
            String reason,
            Money unitCost,
            AdjustmentDirection adjustmentDirection) {
        this.id = Objects.requireNonNull(id, "Identificador da movimentação não pode ser nulo");
        this.type = Objects.requireNonNull(type, "Tipo de movimentação não pode ser nulo");
        this.sku = Objects.requireNonNull(sku, "SKU não pode ser nulo");
        this.sourceWarehouseId = Objects.requireNonNull(
                sourceWarehouseId, "Depósito de origem não pode ser nulo");
        this.destinationWarehouseId = destinationWarehouseId;
        this.quantity = Objects.requireNonNull(quantity, "Quantidade não pode ser nula");
        this.occurredAt = Objects.requireNonNull(occurredAt, "Data não pode ser nula");
        this.responsible = requireText(responsible, "Responsável");
        this.reason = requireText(reason, "Motivo");
        this.unitCost = unitCost;
        this.adjustmentDirection = adjustmentDirection;

        if (!quantity.isPositive()) {
            throw new InvalidMovementException("Quantidade da movimentação deve ser positiva");
        }
        validateMovementFields();
    }

    public static StockMovement entry(
            Sku sku,
            UUID warehouseId,
            Quantity quantity,
            Instant occurredAt,
            String responsible,
            String reason,
            Money unitCost) {
        return new StockMovement(
                UUID.randomUUID(), Type.ENTRY, sku, warehouseId, null, quantity,
                occurredAt, responsible, reason, unitCost, null);
    }

    public static StockMovement exit(
            Sku sku,
            UUID warehouseId,
            Quantity quantity,
            Instant occurredAt,
            String responsible,
            String reason) {
        return new StockMovement(
                UUID.randomUUID(), Type.EXIT, sku, warehouseId, null, quantity,
                occurredAt, responsible, reason, null, null);
    }

    public static StockMovement adjustment(
            Sku sku,
            UUID warehouseId,
            Quantity quantity,
            AdjustmentDirection direction,
            Instant occurredAt,
            String responsible,
            String reason,
            Money unitCost) {
        return new StockMovement(
                UUID.randomUUID(), Type.ADJUSTMENT, sku, warehouseId, null, quantity,
                occurredAt, responsible, reason, unitCost, direction);
    }

    public static StockMovement transfer(
            Sku sku,
            UUID sourceWarehouseId,
            UUID destinationWarehouseId,
            Quantity quantity,
            Instant occurredAt,
            String responsible,
            String reason,
            Money unitCost) {
        return new StockMovement(
                UUID.randomUUID(), Type.TRANSFER, sku, sourceWarehouseId, destinationWarehouseId, quantity,
                occurredAt, responsible, reason, unitCost, null);
    }

    public static StockMovement reconstitute(
            UUID id,
            Type type,
            Sku sku,
            UUID sourceWarehouseId,
            UUID destinationWarehouseId,
            Quantity quantity,
            Instant occurredAt,
            String responsible,
            String reason,
            Money unitCost,
            AdjustmentDirection adjustmentDirection) {
        return new StockMovement(
                id,
                type,
                sku,
                sourceWarehouseId,
                destinationWarehouseId,
                quantity,
                occurredAt,
                responsible,
                reason,
                unitCost,
                adjustmentDirection);
    }

    private void validateMovementFields() {
        switch (type) {
            case ENTRY -> {
                if (unitCost == null || destinationWarehouseId != null || adjustmentDirection != null) {
                    throw new InvalidMovementException("Entrada exige custo e apenas um depósito");
                }
            }
            case EXIT -> {
                if (unitCost != null || destinationWarehouseId != null || adjustmentDirection != null) {
                    throw new InvalidMovementException("Saída exige apenas um depósito");
                }
            }
            case ADJUSTMENT -> {
                if (adjustmentDirection == null || destinationWarehouseId != null) {
                    throw new InvalidMovementException("Ajuste exige direção e apenas um depósito");
                }
                if (adjustmentDirection == AdjustmentDirection.INCREASE && unitCost == null) {
                    throw new InvalidMovementException("Ajuste de entrada exige custo unitário");
                }
                if (adjustmentDirection == AdjustmentDirection.DECREASE && unitCost != null) {
                    throw new InvalidMovementException("Ajuste de saída não aceita custo informado");
                }
            }
            case TRANSFER -> {
                if (destinationWarehouseId == null || sourceWarehouseId.equals(destinationWarehouseId)
                        || unitCost == null || adjustmentDirection != null) {
                    throw new InvalidMovementException("Transferência exige depósitos distintos e custo");
                }
            }
        }
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field + " não pode ser nulo");
        String normalized = value.strip();
        if (normalized.isEmpty()) {
            throw new InvalidMovementException(field + " da movimentação é obrigatório");
        }
        return normalized;
    }

    public UUID id() {
        return id;
    }

    public Type type() {
        return type;
    }

    public Sku sku() {
        return sku;
    }

    public UUID sourceWarehouseId() {
        return sourceWarehouseId;
    }

    public UUID destinationWarehouseId() {
        return destinationWarehouseId;
    }

    public Quantity quantity() {
        return quantity;
    }

    public Instant occurredAt() {
        return occurredAt;
    }

    public String responsible() {
        return responsible;
    }

    public String reason() {
        return reason;
    }

    public Money unitCost() {
        return unitCost;
    }

    public AdjustmentDirection adjustmentDirection() {
        return adjustmentDirection;
    }
}
