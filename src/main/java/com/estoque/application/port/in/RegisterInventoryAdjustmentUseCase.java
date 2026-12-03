package com.estoque.application.port.in;

import com.estoque.domain.model.Money;
import com.estoque.domain.model.Quantity;
import com.estoque.domain.model.Sku;
import com.estoque.domain.model.StockMovement;

import java.util.UUID;

public interface RegisterInventoryAdjustmentUseCase {

    StockMovement execute(Command command);

    record Command(
            Sku sku,
            UUID warehouseId,
            Quantity quantity,
            StockMovement.AdjustmentDirection direction,
            Money unitCost,
            String responsible,
            String reason) {
    }
}
