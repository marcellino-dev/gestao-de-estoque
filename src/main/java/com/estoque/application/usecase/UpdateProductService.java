package com.estoque.application.usecase;

import com.estoque.application.port.in.ResourceNotFoundException;
import com.estoque.application.port.in.CodigoBarrasDuplicadoException;
import com.estoque.application.port.in.UpdateProductUseCase;
import com.estoque.application.port.out.ProductRepository;
import com.estoque.domain.model.Product;

import java.util.Objects;

public class UpdateProductService implements UpdateProductUseCase {

    private final ProductRepository productRepository;

    public UpdateProductService(ProductRepository productRepository) {
        this.productRepository = Objects.requireNonNull(productRepository);
    }

    @Override
    public Product execute(Command command) {
        Objects.requireNonNull(command, "Comando não pode ser nulo");
        Product current = productRepository.findById(command.productId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Produto", String.valueOf(command.productId())));
        if (command.codigoBarras() != null) {
            productRepository.findByCodigoBarras(command.codigoBarras())
                    .filter(existing -> !existing.id().equals(current.id()))
                    .ifPresent(existing -> {
                        throw new CodigoBarrasDuplicadoException(command.codigoBarras().value());
                    });
        }

        Product updated = current.updateDetails(
                command.name(),
                command.category(),
                command.minimumStock(),
                command.codigoBarras());
        return productRepository.save(updated);
    }
}
