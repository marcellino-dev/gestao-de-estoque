package com.estoque.application.port.in;

import com.estoque.domain.model.Warehouse;

import java.util.List;

public interface ListWarehousesUseCase {

    List<Warehouse> execute();
}
