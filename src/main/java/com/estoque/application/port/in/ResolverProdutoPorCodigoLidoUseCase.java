package com.estoque.application.port.in;

import com.estoque.domain.model.Product;
import com.estoque.domain.model.Quantity;
import com.estoque.domain.model.StockBalance;

import java.util.List;

public interface ResolverProdutoPorCodigoLidoUseCase {

    Result execute(Query query);

    record Query(String codigoLido) {
    }

    record Result(Product product, Quantity totalStock, List<StockBalance> stockByWarehouse) {
        public Result {
            stockByWarehouse = List.copyOf(stockByWarehouse);
        }
    }
}
