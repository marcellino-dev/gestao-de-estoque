package com.estoque.adapters.out.persistence.mapper;

import com.estoque.adapters.out.persistence.entity.WarehouseEntity;
import com.estoque.domain.model.Warehouse;
import org.springframework.stereotype.Component;

@Component
public class WarehouseMapper {

    public Warehouse toDomain(WarehouseEntity entity) {
        return new Warehouse(entity.getId(), entity.getCode(), entity.getName(), entity.getLocation());
    }

    public WarehouseEntity toEntity(Warehouse warehouse) {
        return new WarehouseEntity(
                warehouse.id(), warehouse.code(), warehouse.name(), warehouse.location());
    }
}
