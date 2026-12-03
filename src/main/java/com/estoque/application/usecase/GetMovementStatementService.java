package com.estoque.application.usecase;

import com.estoque.application.port.in.GetMovementStatementUseCase;
import com.estoque.application.port.in.ResourceNotFoundException;
import com.estoque.application.port.out.MovementFilter;
import com.estoque.application.port.out.PageResult;
import com.estoque.application.port.out.ProductRepository;
import com.estoque.application.port.out.StockMovementRepository;
import com.estoque.application.port.out.WarehouseRepository;
import com.estoque.domain.model.StockMovement;

import java.util.Objects;

public class GetMovementStatementService implements GetMovementStatementUseCase {

    private final ProductRepository productRepository;
    private final WarehouseRepository warehouseRepository;
    private final StockMovementRepository stockMovementRepository;

    public GetMovementStatementService(
            ProductRepository productRepository,
            WarehouseRepository warehouseRepository,
            StockMovementRepository stockMovementRepository) {
        this.productRepository = Objects.requireNonNull(productRepository);
        this.warehouseRepository = Objects.requireNonNull(warehouseRepository);
        this.stockMovementRepository = Objects.requireNonNull(stockMovementRepository);
    }

    @Override
    public PageResult<StockMovement> execute(Query query) {
        Objects.requireNonNull(query, "Consulta não pode ser nula");
        if (query.pageRequest() == null) {
            throw new IllegalArgumentException("Paginação é obrigatória");
        }
        if (query.sku() != null && productRepository.findBySku(query.sku()).isEmpty()) {
            throw new ResourceNotFoundException("Produto", query.sku().value());
        }
        if (query.warehouseId() != null && warehouseRepository.findById(query.warehouseId()).isEmpty()) {
            throw new ResourceNotFoundException(
                    "Depósito", String.valueOf(query.warehouseId()));
        }

        MovementFilter filter = new MovementFilter(
                query.sku(),
                query.warehouseId(),
                query.type(),
                query.occurredFrom(),
                query.occurredTo(),
                query.oldestFirst());
        return stockMovementRepository.findPage(filter, query.pageRequest());
    }
}
