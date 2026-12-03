package com.estoque.application.port.out;

import com.estoque.domain.model.Product;
import com.estoque.domain.model.CodigoBarras;
import com.estoque.domain.model.Sku;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductRepository {

    Optional<Product> findById(UUID id);

    Optional<Product> findBySku(Sku sku);

    Optional<Product> findByCodigoBarras(CodigoBarras codigoBarras);

    List<Product> findAll();

    Product save(Product product);
}
