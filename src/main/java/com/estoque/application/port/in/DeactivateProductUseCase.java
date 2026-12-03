package com.estoque.application.port.in;

import com.estoque.domain.model.Product;

import java.util.UUID;

public interface DeactivateProductUseCase {

    Product execute(Command command);

    record Command(UUID productId) {
    }
}
