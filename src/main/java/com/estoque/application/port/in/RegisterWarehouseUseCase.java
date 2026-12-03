package com.estoque.application.port.in;

import com.estoque.domain.model.Warehouse;

public interface RegisterWarehouseUseCase {

    Warehouse execute(Command command);

    record Command(String code, String name, String location) {
    }
}
