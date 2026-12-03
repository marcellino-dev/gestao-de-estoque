package com.estoque.application.port.in;

import com.estoque.domain.model.Product;
import com.estoque.domain.model.CodigoBarras;
import com.estoque.domain.model.Quantity;

import java.util.UUID;

public interface UpdateProductUseCase {

    Product execute(Command command);

    record Command(
            UUID productId,
            String name,
            String category,
            Quantity minimumStock,
            CodigoBarras codigoBarras) {
        public Command(UUID productId, String name, String category, Quantity minimumStock) {
            this(productId, name, category, minimumStock, null);
        }
    }
}
