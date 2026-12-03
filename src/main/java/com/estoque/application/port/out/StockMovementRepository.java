package com.estoque.application.port.out;

import com.estoque.domain.model.StockMovement;

public interface StockMovementRepository {

    StockMovement save(StockMovement movement);

    PageResult<StockMovement> findPage(MovementFilter filter, PageRequest pageRequest);
}
