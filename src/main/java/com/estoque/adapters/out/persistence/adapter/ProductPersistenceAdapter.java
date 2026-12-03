package com.estoque.adapters.out.persistence.adapter;

import com.estoque.adapters.out.persistence.mapper.ProductMapper;
import com.estoque.adapters.out.persistence.repository.ProductJpaRepository;
import com.estoque.application.port.in.CodigoBarrasDuplicadoException;
import com.estoque.application.port.out.ProductRepository;
import com.estoque.domain.model.CodigoBarras;
import com.estoque.domain.model.Product;
import com.estoque.domain.model.Sku;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class ProductPersistenceAdapter implements ProductRepository {

    private final ProductJpaRepository repository;
    private final ProductMapper mapper;

    public ProductPersistenceAdapter(ProductJpaRepository repository, ProductMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Product> findById(UUID id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Product> findBySku(Sku sku) {
        return repository.findBySku(sku.value()).map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Product> findByCodigoBarras(CodigoBarras codigoBarras) {
        return repository.findByCodigoBarras(codigoBarras.value()).map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Product> findAll() {
        return repository.findAll().stream().map(mapper::toDomain).toList();
    }

    @Override
    @Transactional
    public Product save(Product product) {
        try {
            return mapper.toDomain(repository.saveAndFlush(mapper.toEntity(product)));
        } catch (DataIntegrityViolationException exception) {
            if (isBarcodeUniqueConstraintViolation(exception) && product.codigoBarras() != null) {
                throw new CodigoBarrasDuplicadoException(
                        product.codigoBarras().value(), exception);
            }
            throw exception;
        }
    }

    private boolean isBarcodeUniqueConstraintViolation(Throwable exception) {
        Throwable current = exception;
        while (current != null) {
            if (current instanceof ConstraintViolationException violation) {
                return "uq_products_codigo_barras".equals(violation.getConstraintName());
            }
            current = current.getCause();
        }
        return false;
    }
}
