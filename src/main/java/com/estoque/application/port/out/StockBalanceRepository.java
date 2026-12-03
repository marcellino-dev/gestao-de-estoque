package com.estoque.application.port.out;

import com.estoque.domain.model.Sku;
import com.estoque.domain.model.StockBalance;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StockBalanceRepository {

    Optional<StockBalance> findBySkuAndWarehouse(Sku sku, UUID warehouseId);

    List<StockBalance> findAllBySku(Sku sku);

    List<StockBalance> findAll();

    StockBalance save(StockBalance balance);
}
