package com.estoque.adapters.out.persistence.repository;

import com.estoque.adapters.out.persistence.entity.ProductEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ProductJpaRepository extends JpaRepository<ProductEntity, UUID> {

    Optional<ProductEntity> findBySku(String sku);

    Optional<ProductEntity> findByCodigoBarras(String codigoBarras);
}
