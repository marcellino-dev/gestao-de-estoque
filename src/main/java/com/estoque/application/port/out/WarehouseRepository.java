package com.estoque.application.port.out;

import com.estoque.domain.model.Warehouse;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WarehouseRepository {

    Optional<Warehouse> findById(UUID id);

    List<Warehouse> findAll();

    Warehouse save(Warehouse warehouse);
}
