package com.estoque.application.usecase;

import com.estoque.application.port.in.ListReplenishmentProductsUseCase;
import com.estoque.application.port.out.ProductRepository;
import com.estoque.application.port.out.StockBalanceRepository;
import com.estoque.domain.model.Product;
import com.estoque.domain.model.ReplenishmentItem;
import com.estoque.domain.service.InventorySummaryService;

import java.util.List;
import java.util.Objects;

public class ListReplenishmentProductsService implements ListReplenishmentProductsUseCase {

    private final ProductRepository productRepository;
    private final StockBalanceRepository stockBalanceRepository;
    private final InventorySummaryService inventorySummaryService;

    public ListReplenishmentProductsService(
            ProductRepository productRepository,
            StockBalanceRepository stockBalanceRepository,
            InventorySummaryService inventorySummaryService) {
        this.productRepository = Objects.requireNonNull(productRepository);
        this.stockBalanceRepository = Objects.requireNonNull(stockBalanceRepository);
        this.inventorySummaryService = Objects.requireNonNull(inventorySummaryService);
    }

    @Override
    public List<ReplenishmentItem> execute() {
        List<Product> products = productRepository.findAll();
        return inventorySummaryService.replenishmentItems(
                products, stockBalanceRepository.findAll());
    }
}
