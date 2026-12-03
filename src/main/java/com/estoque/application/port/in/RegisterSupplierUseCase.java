package com.estoque.application.port.in;

import com.estoque.domain.model.Supplier;

public interface RegisterSupplierUseCase {

    Supplier execute(Command command);

    record Command(String name) {
    }
}
