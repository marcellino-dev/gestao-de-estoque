package com.estoque.application.usecase;

import com.estoque.application.port.in.ListProductsUseCase;
import com.estoque.application.port.out.ProductRepository;
import com.estoque.domain.model.Product;

import java.util.List;
import java.util.Objects;

public class ListProductsService implements ListProductsUseCase {

    private final ProductRepository productRepository;

    public ListProductsService(ProductRepository productRepository) {
        this.productRepository = Objects.requireNonNull(productRepository);
    }

    @Override
    public List<Product> execute() {
        return productRepository.findAll();
    }
}
