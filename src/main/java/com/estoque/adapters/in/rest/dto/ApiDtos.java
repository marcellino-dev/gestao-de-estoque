package com.estoque.adapters.in.rest.dto;

import com.estoque.domain.model.StockMovement;
import com.estoque.domain.model.ReplenishmentItem;
import com.estoque.domain.model.Product;
import com.estoque.domain.model.UnitOfMeasure;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class ApiDtos {

    private ApiDtos() {
    }

    public record RegisterProductRequest(
            @NotBlank @Size(max = 64) String sku,
            @NotBlank @Size(max = 160) String name,
            @NotBlank @Size(max = 120) String category,
            @NotNull UnitOfMeasure unit,
            @NotNull @DecimalMin("0.0") @Digits(integer = 15, fraction = 4) BigDecimal minimumStock,
            String codigoBarras) {
        public RegisterProductRequest(
                String sku,
                String name,
                String category,
                UnitOfMeasure unit,
                BigDecimal minimumStock) {
            this(sku, name, category, unit, minimumStock, null);
        }
    }

    public record UpdateProductRequest(
            @NotBlank @Size(max = 160) String name,
            @NotBlank @Size(max = 120) String category,
            @NotNull @DecimalMin("0.0") @Digits(integer = 15, fraction = 4) BigDecimal minimumStock,
            String codigoBarras) {
        public UpdateProductRequest(String name, String category, BigDecimal minimumStock) {
            this(name, category, minimumStock, null);
        }
    }

    public record RegisterSupplierRequest(
            @NotBlank @Size(max = 160) String name,
            @NotBlank @Size(max = 18) String cnpj) {
    }

    public record RegisterWarehouseRequest(
            @NotBlank @Size(max = 64) String code,
            @NotBlank @Size(max = 160) String name,
            @NotBlank @Size(max = 240) String location) {
    }

    public record EntryRequest(
            @NotBlank @Size(max = 64) String sku,
            @NotNull UUID warehouseId,
            @NotNull @DecimalMin(value = "0.0", inclusive = false)
                    @Digits(integer = 15, fraction = 4) BigDecimal quantity,
            @NotNull @DecimalMin("0.0") @Digits(integer = 15, fraction = 4) BigDecimal unitCost,
            @NotBlank @Size(max = 160) String responsible,
            @NotBlank @Size(max = 500) String reason) {
    }

    public record ExitRequest(
            @NotBlank @Size(max = 64) String sku,
            @NotNull UUID warehouseId,
            @NotNull @DecimalMin(value = "0.0", inclusive = false)
                    @Digits(integer = 15, fraction = 4) BigDecimal quantity,
            @NotBlank @Size(max = 160) String responsible,
            @NotBlank @Size(max = 500) String reason) {
    }

    public record AdjustmentRequest(
            @NotBlank @Size(max = 64) String sku,
            @NotNull UUID warehouseId,
            @NotNull @DecimalMin(value = "0.0", inclusive = false)
                    @Digits(integer = 15, fraction = 4) BigDecimal quantity,
            @NotNull StockMovement.AdjustmentDirection direction,
            @NotBlank @Size(max = 160) String responsible,
            @NotBlank @Size(max = 500) String reason) {
    }

    public record TransferRequest(
            @NotBlank @Size(max = 64) String sku,
            @NotNull UUID sourceWarehouseId,
            @NotNull UUID destinationWarehouseId,
            @NotNull @DecimalMin(value = "0.0", inclusive = false)
                    @Digits(integer = 15, fraction = 4) BigDecimal quantity,
            @NotBlank @Size(max = 160) String responsible,
            @NotBlank @Size(max = 500) String reason) {
    }

    public record ProductResponse(
            UUID id,
            String sku,
            String name,
            String category,
            UnitOfMeasure unit,
            BigDecimal minimumStock,
            boolean active,
            String codigoBarras) {
    }

    public record SupplierResponse(UUID id, String name, String cnpj) {
    }

    public record WarehouseResponse(UUID id, String code, String name, String location) {
    }

    public record ReplenishmentResponse(
            UUID id,
            String sku,
            String name,
            String category,
            UnitOfMeasure unit,
            BigDecimal currentStock,
            BigDecimal minimumStock,
            BigDecimal shortage) {
        public static ReplenishmentResponse from(ReplenishmentItem item) {
            Product product = item.product();
            return new ReplenishmentResponse(
                    product.id(),
                    product.sku().value(),
                    product.name(),
                    product.category(),
                    product.unit(),
                    item.currentStock().value(),
                    product.minimumStock().value(),
                    item.shortage().value());
        }
    }

    public record StockMovementResponse(
            UUID id,
            StockMovement.Type type,
            String sku,
            UUID sourceWarehouseId,
            UUID destinationWarehouseId,
            BigDecimal quantity,
            Instant occurredAt,
            String responsible,
            String reason,
            BigDecimal unitCost,
            StockMovement.AdjustmentDirection adjustmentDirection) {
    }

    public record StockBalanceResponse(
            String sku,
            UUID warehouseId,
            BigDecimal quantity,
            BigDecimal averageUnitCost) {
    }

    public record ProductScanResponse(
            ProductResponse product,
            BigDecimal totalStock,
            List<StockBalanceResponse> stockByWarehouse) {
        public ProductScanResponse {
            stockByWarehouse = List.copyOf(stockByWarehouse);
        }
    }

    public record InventoryValueResponse(BigDecimal totalValue) {
    }

    public record PageResponse<T>(
            List<T> content,
            int page,
            int size,
            long totalElements,
            long totalPages) {
        public PageResponse {
            content = List.copyOf(content);
        }
    }
}
