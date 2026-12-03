package com.estoque.application.port.out;

import com.estoque.domain.model.Supplier;

import java.util.List;

public interface SupplierRepository {

    List<Supplier> findAll();

    Supplier save(Supplier supplier);
}
