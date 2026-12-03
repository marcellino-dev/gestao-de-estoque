package com.estoque.domain.model;

import com.estoque.domain.exception.InactiveProductException;
import com.estoque.domain.exception.InvalidMovementException;

import java.util.Objects;
import java.util.UUID;

public record StockBalance(
        Sku sku,
        UUID warehouseId,
        Quantity quantity,
        Money averageUnitCost) {

    public StockBalance {
        Objects.requireNonNull(sku, "SKU não pode ser nulo");
        Objects.requireNonNull(warehouseId, "Depósito não pode ser nulo");
        Objects.requireNonNull(quantity, "Saldo não pode ser nulo");
        Objects.requireNonNull(averageUnitCost, "Custo médio não pode ser nulo");
    }

    public static StockBalance empty(Product product, UUID warehouseId) {
        return new StockBalance(product.sku(), warehouseId, Quantity.zero(), Money.zero());
    }

    public StockBalance apply(Product product, StockMovement movement) {
        validateProductAndMovement(product, movement);
        movement.quantity().validateFor(product.unit());

        return switch (movement.type()) {
            case ENTRY -> {
                requireSourceWarehouse(movement);
                yield add(movement.quantity(), movement.unitCost());
            }
            case EXIT -> {
                requireSourceWarehouse(movement);
                yield remove(movement.quantity());
            }
            case ADJUSTMENT -> {
                requireSourceWarehouse(movement);
                if (movement.adjustmentDirection() == StockMovement.AdjustmentDirection.INCREASE) {
                    yield add(movement.quantity(), movement.unitCost());
                }
                yield remove(movement.quantity());
            }
            case TRANSFER -> applyTransferSide(movement);
        };
    }

    private StockBalance add(Quantity addedQuantity, Money addedUnitCost) {
        Quantity nextQuantity = quantity.add(addedQuantity);
        Money nextAverageCost = Money.weightedAverage(
                averageUnitCost, quantity, addedUnitCost, addedQuantity);
        return new StockBalance(sku, warehouseId, nextQuantity, nextAverageCost);
    }

    private StockBalance remove(Quantity removedQuantity) {
        return new StockBalance(
                sku, warehouseId, quantity.subtract(removedQuantity), averageUnitCost);
    }

    private StockBalance applyTransferSide(StockMovement movement) {
        if (warehouseId.equals(movement.sourceWarehouseId())) {
            return remove(movement.quantity());
        }
        if (warehouseId.equals(movement.destinationWarehouseId())) {
            return add(movement.quantity(), movement.unitCost());
        }
        throw new InvalidMovementException("Depósito não participa da transferência");
    }

    private void validateProductAndMovement(Product product, StockMovement movement) {
        Objects.requireNonNull(product, "Produto não pode ser nulo");
        Objects.requireNonNull(movement, "Movimentação não pode ser nula");
        if (!product.active()) {
            throw new InactiveProductException();
        }
        if (!sku.equals(product.sku()) || !movement.sku().equals(product.sku())) {
            throw new InvalidMovementException("Produto, saldo e movimentação não correspondem");
        }
    }

    private void requireSourceWarehouse(StockMovement movement) {
        if (!warehouseId.equals(movement.sourceWarehouseId())) {
            throw new InvalidMovementException("Movimentação pertence a outro depósito");
        }
    }
}
