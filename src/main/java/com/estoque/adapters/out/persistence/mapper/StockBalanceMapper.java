package com.estoque.adapters.out.persistence.mapper;

import com.estoque.adapters.out.persistence.entity.ProductEntity;
import com.estoque.adapters.out.persistence.entity.StockBalanceEntity;
import com.estoque.adapters.out.persistence.entity.WarehouseEntity;
import com.estoque.domain.model.Money;
import com.estoque.domain.model.Quantity;
import com.estoque.domain.model.Sku;
import com.estoque.domain.model.StockBalance;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class StockBalanceMapper {

    public StockBalance toDomain(StockBalanceEntity entity) {
        return new StockBalance(
                new Sku(entity.getProduct().getSku()),
                entity.getWarehouse().getId(),
                new Quantity(entity.getQuantity()),
                new Money(entity.getAverageUnitCost()));
    }

    public StockBalanceEntity toEntity(
            StockBalance balance,
            ProductEntity product,
            WarehouseEntity warehouse) {
        return new StockBalanceEntity(
                UUID.randomUUID(),
                product,
                warehouse,
                balance.quantity().value(),
                balance.averageUnitCost().amount());
    }
}
