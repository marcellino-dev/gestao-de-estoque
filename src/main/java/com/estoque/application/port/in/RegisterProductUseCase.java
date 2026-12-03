package com.estoque.application.port.in;

import com.estoque.domain.model.Product;
import com.estoque.domain.model.CodigoBarras;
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
            Quantity minimumStock,
            CodigoBarras codigoBarras) {
        public Command(
                Sku sku,
                String name,
                String category,
                UnitOfMeasure unit,
                Quantity minimumStock) {
            this(sku, name, category, unit, minimumStock, null);
        }
    }
}
