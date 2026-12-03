package com.estoque.adapters.out.persistence.adapter;

import com.estoque.adapters.out.persistence.mapper.WarehouseMapper;
import com.estoque.adapters.out.persistence.repository.WarehouseJpaRepository;
import com.estoque.application.port.out.WarehouseRepository;
import com.estoque.domain.model.Warehouse;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class WarehousePersistenceAdapter implements WarehouseRepository {

    private final WarehouseJpaRepository repository;
    private final WarehouseMapper mapper;

    public WarehousePersistenceAdapter(WarehouseJpaRepository repository, WarehouseMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Warehouse> findById(UUID id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Warehouse> findAll() {
        return repository.findAll().stream().map(mapper::toDomain).toList();
    }

    @Override
    @Transactional
    public Warehouse save(Warehouse warehouse) {
        return mapper.toDomain(repository.save(mapper.toEntity(warehouse)));
    }
}
