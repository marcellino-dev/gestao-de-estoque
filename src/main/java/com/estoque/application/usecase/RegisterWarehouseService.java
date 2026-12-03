package com.estoque.application.usecase;

import com.estoque.application.port.in.RegisterWarehouseUseCase;
import com.estoque.application.port.out.WarehouseRepository;
import com.estoque.domain.model.Warehouse;

import java.util.Objects;

public class RegisterWarehouseService implements RegisterWarehouseUseCase {

    private final WarehouseRepository warehouseRepository;

    public RegisterWarehouseService(WarehouseRepository warehouseRepository) {
        this.warehouseRepository = Objects.requireNonNull(warehouseRepository);
    }

    @Override
    public Warehouse execute(Command command) {
        Objects.requireNonNull(command, "Comando não pode ser nulo");
        return warehouseRepository.save(Warehouse.create(command.code(), command.name(), command.location()));
    }
}
