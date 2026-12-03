package com.estoque.adapters.out.persistence.adapter;

import com.estoque.adapters.out.persistence.mapper.SupplierMapper;
import com.estoque.adapters.out.persistence.repository.SupplierJpaRepository;
import com.estoque.application.port.out.SupplierRepository;
import com.estoque.domain.model.Supplier;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
@Repository
public class SupplierPersistenceAdapter implements SupplierRepository {

    private final SupplierJpaRepository repository;
    private final SupplierMapper mapper;

    public SupplierPersistenceAdapter(SupplierJpaRepository repository, SupplierMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public Supplier save(Supplier supplier) {
        return mapper.toDomain(repository.save(mapper.toEntity(supplier)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Supplier> findAll() {
        return repository.findAll().stream().map(mapper::toDomain).toList();
    }
}
