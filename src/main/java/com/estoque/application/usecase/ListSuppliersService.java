package com.estoque.application.usecase;

import com.estoque.application.port.in.ListSuppliersUseCase;
import com.estoque.application.port.out.SupplierRepository;
import com.estoque.domain.model.Supplier;

import java.util.List;
import java.util.Objects;

public class ListSuppliersService implements ListSuppliersUseCase {

    private final SupplierRepository supplierRepository;

    public ListSuppliersService(SupplierRepository supplierRepository) {
        this.supplierRepository = Objects.requireNonNull(supplierRepository);
    }

    @Override
    public List<Supplier> execute() {
        return supplierRepository.findAll();
    }
}
