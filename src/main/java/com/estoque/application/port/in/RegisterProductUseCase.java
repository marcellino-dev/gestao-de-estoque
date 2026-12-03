package com.estoque.application.port.in;

import com.estoque.domain.model.Product;
import com.estoque.domain.model.Quantity;
import com.estoque.domain.model.Sku;
import com.estoque.domain.model.UnitOfMeasure;

public interface RegisterProductUseCase {

    Product execute(Command command);

    record Command(
            Sku sku,
            String name,
            String category,
            UnitOfMeasure unit,
            Quantity minimumStock) {
    }
}
