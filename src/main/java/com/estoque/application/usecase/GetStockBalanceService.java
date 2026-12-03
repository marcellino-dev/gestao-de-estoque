package com.estoque.application.usecase;

import com.estoque.application.port.in.GetStockBalanceUseCase;
import com.estoque.application.port.in.ResourceNotFoundException;
import com.estoque.application.port.out.ProductRepository;
import com.estoque.application.port.out.StockBalanceRepository;
import com.estoque.application.port.out.WarehouseRepository;
import com.estoque.domain.model.Product;
import com.estoque.domain.model.Sku;
import com.estoque.domain.model.StockBalance;

import java.util.Objects;

public class GetStockBalanceService implements GetStockBalanceUseCase {

    private final ProductRepository productRepository;
    private final WarehouseRepository warehouseRepository;
    private final StockBalanceRepository stockBalanceRepository;

    public GetStockBalanceService(
            ProductRepository productRepository,
            WarehouseRepository warehouseRepository,
            StockBalanceRepository stockBalanceRepository) {
        this.productRepository = Objects.requireNonNull(productRepository);
        this.warehouseRepository = Objects.requireNonNull(warehouseRepository);
        this.stockBalanceRepository = Objects.requireNonNull(stockBalanceRepository);
    }

    @Override
    public StockBalance execute(Query query) {
        Objects.requireNonNull(query, "Consulta não pode ser nula");
        Sku sku = new Sku(query.sku());
        Product product = productRepository.findBySku(sku)
                .orElseThrow(() -> new ResourceNotFoundException("Produto", sku.value()));
        warehouseRepository.findById(query.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Depósito", String.valueOf(query.warehouseId())));

        return stockBalanceRepository.findBySkuAndWarehouse(sku, query.warehouseId())
                .orElseGet(() -> StockBalance.empty(product, query.warehouseId()));
    }
}
