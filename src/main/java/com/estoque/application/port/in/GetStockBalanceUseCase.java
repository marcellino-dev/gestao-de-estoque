package com.estoque.application.port.in;

import com.estoque.domain.model.StockBalance;

import java.util.UUID;

public interface GetStockBalanceUseCase {

    StockBalance execute(Query query);

    record Query(String sku, UUID warehouseId) {
    }
}
