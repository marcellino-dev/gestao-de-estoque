package com.estoque.application.port.in;

import com.estoque.application.port.out.PageRequest;
import com.estoque.application.port.out.PageResult;
import com.estoque.domain.model.Sku;
import com.estoque.domain.model.StockMovement;

import java.time.Instant;
import java.util.UUID;

public interface GetMovementStatementUseCase {

    PageResult<StockMovement> execute(Query query);

    record Query(
            Sku sku,
            UUID warehouseId,
            StockMovement.Type type,
            Instant occurredFrom,
            Instant occurredTo,
            PageRequest pageRequest,
            boolean oldestFirst) {

        public Query(
                Sku sku,
                UUID warehouseId,
                StockMovement.Type type,
                Instant occurredFrom,
                Instant occurredTo,
                PageRequest pageRequest) {
            this(sku, warehouseId, type, occurredFrom, occurredTo, pageRequest, false);
        }
    }
}
