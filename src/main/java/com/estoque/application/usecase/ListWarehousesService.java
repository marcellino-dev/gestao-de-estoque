package com.estoque.application.usecase;

import com.estoque.application.port.in.ListWarehousesUseCase;
import com.estoque.application.port.out.WarehouseRepository;
import com.estoque.domain.model.Warehouse;

import java.util.List;
import java.util.Objects;

public class ListWarehousesService implements ListWarehousesUseCase {

    private final WarehouseRepository warehouseRepository;

    public ListWarehousesService(WarehouseRepository warehouseRepository) {
        this.warehouseRepository = Objects.requireNonNull(warehouseRepository);
    }

    @Override
    public List<Warehouse> execute() {
        return warehouseRepository.findAll();
    }
}
