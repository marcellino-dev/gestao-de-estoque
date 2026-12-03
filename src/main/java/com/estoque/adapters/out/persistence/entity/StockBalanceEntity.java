package com.estoque.adapters.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(
        name = "stock_balances",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_stock_balance_product_warehouse",
                columnNames = {"product_id", "warehouse_id"}))
public class StockBalanceEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private ProductEntity product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warehouse_id", nullable = false)
    private WarehouseEntity warehouse;

    @Column(nullable = false, precision = 19, scale = 6)
    private BigDecimal quantity;

    @Column(name = "average_unit_cost", nullable = false, precision = 19, scale = 2)
    private BigDecimal averageUnitCost;

    @Version
    @Column(nullable = false)
    private Long version;

    protected StockBalanceEntity() {
    }

    public StockBalanceEntity(
            UUID id,
            ProductEntity product,
            WarehouseEntity warehouse,
            BigDecimal quantity,
            BigDecimal averageUnitCost) {
        this.id = id;
        this.product = product;
        this.warehouse = warehouse;
        this.quantity = quantity;
        this.averageUnitCost = averageUnitCost;
    }

    public void update(BigDecimal quantity, BigDecimal averageUnitCost) {
        this.quantity = quantity;
        this.averageUnitCost = averageUnitCost;
    }

    public UUID getId() {
        return id;
    }

    public ProductEntity getProduct() {
        return product;
    }

    public WarehouseEntity getWarehouse() {
        return warehouse;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public BigDecimal getAverageUnitCost() {
        return averageUnitCost;
    }

    public Long getVersion() {
        return version;
    }
}
