package com.estoque.domain.service;

import com.estoque.domain.exception.InvalidMovementException;
import com.estoque.domain.exception.InactiveProductException;
import com.estoque.domain.model.Product;
import com.estoque.domain.model.Quantity;
import com.estoque.domain.model.StockBalance;
import com.estoque.domain.model.StockMovement;

import java.time.Instant;
import java.util.Objects;

public class StockTransferService {

    public TransferResult transfer(
            Product product,
            StockBalance source,
            StockBalance destination,
            Quantity quantity,
            Instant occurredAt,
            String responsible,
            String reason) {
        Objects.requireNonNull(product, "Produto não pode ser nulo");
        Objects.requireNonNull(source, "Saldo de origem não pode ser nulo");
        Objects.requireNonNull(destination, "Saldo de destino não pode ser nulo");
        Objects.requireNonNull(quantity, "Quantidade não pode ser nula");

        if (!product.active()) {
            throw new InactiveProductException();
        }
        if (!source.sku().equals(product.sku())
                || !destination.sku().equals(product.sku())
                || source.warehouseId().equals(destination.warehouseId())) {
            throw new InvalidMovementException(
                    "Transferência exige saldos do produto em depósitos distintos");
        }
        quantity.validateFor(product.unit());

        StockMovement movement = StockMovement.transfer(
                product.sku(),
                source.warehouseId(),
                destination.warehouseId(),
                quantity,
                occurredAt,
                responsible,
                reason,
                source.averageUnitCost());

        StockBalance updatedSource = source.apply(product, movement);
        StockBalance updatedDestination = destination.apply(product, movement);
        return new TransferResult(movement, updatedSource, updatedDestination);
    }
}
