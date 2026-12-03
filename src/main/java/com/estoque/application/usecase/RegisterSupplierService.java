package com.estoque.application.usecase;

import com.estoque.application.port.in.RegisterSupplierUseCase;
import com.estoque.application.port.out.SupplierRepository;
import com.estoque.domain.model.Supplier;

import java.util.Objects;

public class RegisterSupplierService implements RegisterSupplierUseCase {

    private final SupplierRepository supplierRepository;

    public RegisterSupplierService(SupplierRepository supplierRepository) {
        this.supplierRepository = Objects.requireNonNull(supplierRepository);
    }

    @Override
    public Supplier execute(Command command) {
        Objects.requireNonNull(command, "Comando não pode ser nulo");
        return supplierRepository.save(Supplier.create(command.name(), command.cnpj()));
    }
}
