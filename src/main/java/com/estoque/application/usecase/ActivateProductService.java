package com.estoque.application.usecase;

import com.estoque.application.port.in.ActivateProductUseCase;
import com.estoque.application.port.in.ResourceNotFoundException;
import com.estoque.application.port.out.ProductRepository;
import com.estoque.domain.model.Product;

import java.util.Objects;

public class ActivateProductService implements ActivateProductUseCase {

    private final ProductRepository productRepository;

    public ActivateProductService(ProductRepository productRepository) {
        this.productRepository = Objects.requireNonNull(productRepository);
    }

    @Override
    public Product execute(Command command) {
        Objects.requireNonNull(command, "Comando não pode ser nulo");
        Product product = productRepository.findById(command.productId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Produto", String.valueOf(command.productId())));
        return productRepository.save(product.activate());
    }
}
