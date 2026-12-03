package com.estoque.adapters.in.rest.mapper;

import com.estoque.adapters.in.rest.dto.ApiDtos.PageResponse;
import com.estoque.adapters.in.rest.dto.ApiDtos.ProductResponse;
import com.estoque.adapters.in.rest.dto.ApiDtos.StockBalanceResponse;
import com.estoque.adapters.in.rest.dto.ApiDtos.StockMovementResponse;
import com.estoque.adapters.in.rest.dto.ApiDtos.SupplierResponse;
import com.estoque.adapters.in.rest.dto.ApiDtos.WarehouseResponse;
import com.estoque.application.port.out.PageResult;
import com.estoque.domain.model.Money;
import com.estoque.domain.model.Product;
import com.estoque.domain.model.Quantity;
import com.estoque.domain.model.StockBalance;
import com.estoque.domain.model.StockMovement;
import com.estoque.domain.model.Supplier;
import com.estoque.domain.model.Warehouse;

import java.util.List;

public final class RestMapper {

    private RestMapper() {
    }

    public static ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.id(),
                product.sku().value(),
                product.name(),
                product.category(),
                product.unit(),
                product.minimumStock().value(),
                product.active(),
                product.codigoBarras() == null ? null : product.codigoBarras().value());
    }

    public static SupplierResponse toResponse(Supplier supplier) {
        return new SupplierResponse(
                supplier.id(),
                supplier.name(),
                supplier.cnpj() == null ? null : supplier.cnpj().value());
    }

    public static WarehouseResponse toResponse(Warehouse warehouse) {
        return new WarehouseResponse(
                warehouse.id(), warehouse.code(), warehouse.name(), warehouse.location());
    }

    public static StockMovementResponse toResponse(StockMovement movement) {
        return new StockMovementResponse(
                movement.id(),
                movement.type(),
                movement.sku().value(),
                movement.sourceWarehouseId(),
                movement.destinationWarehouseId(),
                movement.quantity().value(),
                movement.occurredAt(),
                movement.responsible(),
                movement.reason(),
                movement.unitCost() == null ? null : movement.unitCost().amount(),
                movement.adjustmentDirection());
    }

    public static StockBalanceResponse toResponse(StockBalance balance) {
        return new StockBalanceResponse(
                balance.sku().value(),
                balance.warehouseId(),
                balance.quantity().value(),
                balance.averageUnitCost().amount());
    }

    public static PageResponse<StockMovementResponse> toResponse(PageResult<StockMovement> page) {
        List<StockMovementResponse> content = page.content().stream()
                .map(RestMapper::toResponse)
                .toList();
        return new PageResponse<>(
                content, page.page(), page.size(), page.totalElements(), page.totalPages());
    }

    public static Quantity quantity(java.math.BigDecimal value) {
        return new Quantity(value);
    }

    public static Money money(java.math.BigDecimal value) {
        return new Money(value);
    }
}
