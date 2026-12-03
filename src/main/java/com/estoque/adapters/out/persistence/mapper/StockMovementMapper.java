package com.estoque.adapters.out.persistence.mapper;

import com.estoque.adapters.out.persistence.entity.ProductEntity;
import com.estoque.adapters.out.persistence.entity.StockMovementEntity;
import com.estoque.adapters.out.persistence.entity.WarehouseEntity;
import com.estoque.domain.model.Money;
import com.estoque.domain.model.Quantity;
import com.estoque.domain.model.Sku;
import com.estoque.domain.model.StockMovement;
import org.springframework.stereotype.Component;

@Component
public class StockMovementMapper {

    public StockMovement toDomain(StockMovementEntity entity) {
        return StockMovement.reconstitute(
                entity.getId(),
                StockMovement.Type.valueOf(entity.getType()),
                new Sku(entity.getProduct().getSku()),
                entity.getSourceWarehouse().getId(),
                entity.getDestinationWarehouse() == null
                        ? null
                        : entity.getDestinationWarehouse().getId(),
                new Quantity(entity.getQuantity()),
                entity.getOccurredAt(),
                entity.getResponsible(),
                entity.getReason(),
                entity.getUnitCost() == null ? null : new Money(entity.getUnitCost()),
                entity.getAdjustmentDirection() == null
                        ? null
                        : StockMovement.AdjustmentDirection.valueOf(entity.getAdjustmentDirection()));
    }

    public StockMovementEntity toEntity(
            StockMovement movement,
            ProductEntity product,
            WarehouseEntity sourceWarehouse,
            WarehouseEntity destinationWarehouse) {
        return new StockMovementEntity(
                movement.id(),
                product,
                sourceWarehouse,
                destinationWarehouse,
                movement.type().name(),
                movement.quantity().value(),
                movement.occurredAt(),
                movement.responsible(),
                movement.reason(),
                movement.unitCost() == null ? null : movement.unitCost().amount(),
                movement.adjustmentDirection() == null
                        ? null
                        : movement.adjustmentDirection().name());
    }
}
