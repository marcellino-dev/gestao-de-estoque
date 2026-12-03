package com.estoque.application.port.in;

import com.estoque.domain.model.Product;

import java.util.List;

public interface ListReplenishmentProductsUseCase {

    List<Product> execute();
}
