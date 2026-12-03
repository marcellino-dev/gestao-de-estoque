package com.estoque.application.usecase;

import com.estoque.application.port.in.RegisterProductUseCase;
import com.estoque.application.port.in.CodigoBarrasDuplicadoException;
import com.estoque.application.port.in.ResourceConflictException;
import com.estoque.application.port.out.ProductRepository;
import com.estoque.domain.model.CodigoBarras;
import com.estoque.domain.model.Product;

import java.util.Objects;
import java.util.UUID;

public class RegisterProductService implements RegisterProductUseCase {

    private final ProductRepository productRepository;

    public RegisterProductService(ProductRepository productRepository) {
        this.productRepository = Objects.requireNonNull(productRepository);
    }

    @Override
    public Product execute(Command command) {
        Objects.requireNonNull(command, "Comando não pode ser nulo");
        if (productRepository.findBySku(command.sku()).isPresent()) {
            throw new ResourceConflictException("Já existe produto com SKU " + command.sku().value());
        }
        ensureCodigoBarrasIsAvailable(command.codigoBarras(), null);

        Product product = Product.create(
                command.sku(),
                command.name(),
                command.category(),
                command.unit(),
                command.minimumStock(),
                command.codigoBarras());
        return productRepository.save(product);
    }

    private void ensureCodigoBarrasIsAvailable(
            CodigoBarras codigoBarras,
            UUID currentProductId) {
        if (codigoBarras == null) {
            return;
        }
        productRepository.findByCodigoBarras(codigoBarras)
                .filter(existing -> !existing.id().equals(currentProductId))
                .ifPresent(existing -> {
                    throw new CodigoBarrasDuplicadoException(codigoBarras.value());
                });
    }
}
