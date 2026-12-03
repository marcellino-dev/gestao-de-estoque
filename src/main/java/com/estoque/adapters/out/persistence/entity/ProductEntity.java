package com.estoque.adapters.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "products")
public class ProductEntity {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 80)
    private String sku;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 120)
    private String category;

    @Column(nullable = false, length = 32)
    private String unit;

    @Column(name = "minimum_stock", nullable = false, precision = 19, scale = 6)
    private BigDecimal minimumStock;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "codigo_barras", length = 14)
    private String codigoBarras;

    protected ProductEntity() {
    }

    public ProductEntity(
            UUID id,
            String sku,
            String name,
            String category,
            String unit,
            BigDecimal minimumStock,
            boolean active,
            String codigoBarras) {
        this.id = id;
        this.sku = sku;
        this.name = name;
        this.category = category;
        this.unit = unit;
        this.minimumStock = minimumStock;
        this.active = active;
        this.codigoBarras = codigoBarras;
    }

    public UUID getId() {
        return id;
    }

    public String getSku() {
        return sku;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public String getUnit() {
        return unit;
    }

    public BigDecimal getMinimumStock() {
        return minimumStock;
    }

    public boolean isActive() {
        return active;
    }

    public String getCodigoBarras() {
        return codigoBarras;
    }
}
