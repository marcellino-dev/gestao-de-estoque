package com.estoque.application.port.in;

import com.estoque.domain.model.Supplier;
import com.estoque.domain.model.Cnpj;

public interface RegisterSupplierUseCase {

    Supplier execute(Command command);

    record Command(String name, Cnpj cnpj) {
    }
}
