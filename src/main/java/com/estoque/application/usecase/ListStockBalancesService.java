package com.estoque.application.usecase;

import com.estoque.application.port.in.ListStockBalancesUseCase;
import com.estoque.application.port.out.StockBalanceRepository;
import com.estoque.domain.model.StockBalance;

import java.util.List;
import java.util.Objects;

public class ListStockBalancesService implements ListStockBalancesUseCase {

    private final StockBalanceRepository stockBalanceRepository;

    public ListStockBalancesService(StockBalanceRepository stockBalanceRepository) {
        this.stockBalanceRepository = Objects.requireNonNull(stockBalanceRepository);
    }

    @Override
    public List<StockBalance> execute() {
        return stockBalanceRepository.findAll();
    }
}
