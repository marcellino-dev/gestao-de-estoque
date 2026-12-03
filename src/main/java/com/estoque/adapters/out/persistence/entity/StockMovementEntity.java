package com.estoque.adapters.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "stock_movements")
public class StockMovementEntity {

    @Id
    @Column(updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false, updatable = false)
    private ProductEntity product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_warehouse_id", nullable = false, updatable = false)
    private WarehouseEntity sourceWarehouse;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "destination_warehouse_id", updatable = false)
    private WarehouseEntity destinationWarehouse;

    @Column(name = "type", nullable = false, length = 24, updatable = false)
    private String type;

    @Column(nullable = false, precision = 19, scale = 6, updatable = false)
    private BigDecimal quantity;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    @Column(nullable = false, length = 160, updatable = false)
    private String responsible;

    @Column(nullable = false, length = 500, updatable = false)
    private String reason;

    @Column(name = "unit_cost", precision = 19, scale = 2, updatable = false)
    private BigDecimal unitCost;

    @Column(name = "adjustment_direction", length = 16, updatable = false)
    private String adjustmentDirection;

    protected StockMovementEntity() {
    }

    public StockMovementEntity(
            UUID id,
            ProductEntity product,
            WarehouseEntity sourceWarehouse,
            WarehouseEntity destinationWarehouse,
            String type,
            BigDecimal quantity,
            Instant occurredAt,
            String responsible,
            String reason,
            BigDecimal unitCost,
            String adjustmentDirection) {
        this.id = id;
        this.product = product;
        this.sourceWarehouse = sourceWarehouse;
        this.destinationWarehouse = destinationWarehouse;
        this.type = type;
        this.quantity = quantity;
        this.occurredAt = occurredAt;
        this.responsible = responsible;
        this.reason = reason;
        this.unitCost = unitCost;
        this.adjustmentDirection = adjustmentDirection;
    }

    public UUID getId() {
        return id;
    }

    public ProductEntity getProduct() {
        return product;
    }

    public WarehouseEntity getSourceWarehouse() {
        return sourceWarehouse;
    }

    public WarehouseEntity getDestinationWarehouse() {
        return destinationWarehouse;
    }

    public String getType() {
        return type;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public String getResponsible() {
        return responsible;
    }

    public String getReason() {
        return reason;
    }

    public BigDecimal getUnitCost() {
        return unitCost;
    }

    public String getAdjustmentDirection() {
        return adjustmentDirection;
    }
}
