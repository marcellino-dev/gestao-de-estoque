package com.estoque.adapters.out.persistence.mapper;

import com.estoque.adapters.out.persistence.entity.SupplierEntity;
import com.estoque.domain.model.Cnpj;
import com.estoque.domain.model.Supplier;
import org.springframework.stereotype.Component;

@Component
public class SupplierMapper {

    public Supplier toDomain(SupplierEntity entity) {
        return new Supplier(
                entity.getId(),
                entity.getName(),
                entity.getCnpj() == null ? null : new Cnpj(entity.getCnpj()));
    }

    public SupplierEntity toEntity(Supplier supplier) {
        return new SupplierEntity(
                supplier.id(),
                supplier.name(),
                supplier.cnpj() == null ? null : supplier.cnpj().value());
    }
}
