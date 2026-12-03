package com.estoque.application.usecase;

import com.estoque.application.port.in.GetInventoryValueUseCase;
import com.estoque.application.port.out.StockBalanceRepository;
import com.estoque.domain.model.Money;
import com.estoque.domain.service.InventorySummaryService;

import java.util.Objects;

public class GetInventoryValueService implements GetInventoryValueUseCase {

    private final StockBalanceRepository stockBalanceRepository;
    private final InventorySummaryService inventorySummaryService;

    public GetInventoryValueService(
            StockBalanceRepository stockBalanceRepository,
            InventorySummaryService inventorySummaryService) {
        this.stockBalanceRepository = Objects.requireNonNull(stockBalanceRepository);
        this.inventorySummaryService = Objects.requireNonNull(inventorySummaryService);
    }

    @Override
    public Money execute() {
        return inventorySummaryService.totalInventoryValue(stockBalanceRepository.findAll());
    }
}
