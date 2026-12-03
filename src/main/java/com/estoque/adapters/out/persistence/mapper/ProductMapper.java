package com.estoque.adapters.out.persistence.mapper;

import com.estoque.adapters.out.persistence.entity.ProductEntity;
import com.estoque.domain.model.CodigoBarras;
import com.estoque.domain.model.Product;
import com.estoque.domain.model.Quantity;
import com.estoque.domain.model.Sku;
import com.estoque.domain.model.UnitOfMeasure;
import org.springframework.stereotype.Component;

@Component
public class ProductMapper {

    public Product toDomain(ProductEntity entity) {
        return new Product(
                entity.getId(),
                new Sku(entity.getSku()),
                entity.getName(),
                entity.getCategory(),
                UnitOfMeasure.valueOf(entity.getUnit()),
                new Quantity(entity.getMinimumStock()),
                entity.isActive(),
                entity.getCodigoBarras() == null
                        ? null : new CodigoBarras(entity.getCodigoBarras()));
    }

    public ProductEntity toEntity(Product product) {
        return new ProductEntity(
                product.id(),
                product.sku().value(),
                product.name(),
                product.category(),
                product.unit().name(),
                product.minimumStock().value(),
                product.active(),
                product.codigoBarras() == null ? null : product.codigoBarras().value());
    }
}
