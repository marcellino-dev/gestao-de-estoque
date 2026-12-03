package com.estoque.application.port.out;

import com.estoque.domain.model.Supplier;

public interface SupplierRepository {

    Supplier save(Supplier supplier);
}
