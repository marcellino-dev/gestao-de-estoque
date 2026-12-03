package com.estoque.application.port.in;

import com.estoque.domain.model.StockBalance;

import java.util.List;

public interface ListStockBalancesUseCase {

    List<StockBalance> execute();
}
