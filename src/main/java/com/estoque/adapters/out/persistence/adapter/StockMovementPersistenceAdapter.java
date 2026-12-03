package com.estoque.adapters.out.persistence.adapter;

import com.estoque.adapters.out.persistence.entity.ProductEntity;
import com.estoque.adapters.out.persistence.entity.StockMovementEntity;
import com.estoque.adapters.out.persistence.entity.WarehouseEntity;
import com.estoque.adapters.out.persistence.mapper.StockMovementMapper;
import com.estoque.adapters.out.persistence.repository.ProductJpaRepository;
import com.estoque.adapters.out.persistence.repository.StockMovementJpaRepository;
import com.estoque.adapters.out.persistence.repository.WarehouseJpaRepository;
import com.estoque.application.port.in.ResourceConflictException;
import com.estoque.application.port.out.MovementFilter;
import com.estoque.application.port.out.PageRequest;
import com.estoque.application.port.out.PageResult;
import com.estoque.application.port.out.StockMovementRepository;
import com.estoque.domain.model.StockMovement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class StockMovementPersistenceAdapter implements StockMovementRepository {

    private final StockMovementJpaRepository repository;
    private final ProductJpaRepository productRepository;
    private final WarehouseJpaRepository warehouseRepository;
    private final StockMovementMapper mapper;

    public StockMovementPersistenceAdapter(
            StockMovementJpaRepository repository,
            ProductJpaRepository productRepository,
            WarehouseJpaRepository warehouseRepository,
            StockMovementMapper mapper) {
        this.repository = repository;
        this.productRepository = productRepository;
        this.warehouseRepository = warehouseRepository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public StockMovement save(StockMovement movement) {
        if (repository.existsById(movement.id())) {
            throw new ResourceConflictException(
                    "Movimentações são imutáveis e não podem ser substituídas");
        }
        ProductEntity product = productRepository.findBySku(movement.sku().value())
                .orElseThrow(() -> new IllegalStateException(
                        "Produto não encontrado para movimentação " + movement.sku().value()));
        WarehouseEntity source = warehouseRepository.findById(movement.sourceWarehouseId())
                .orElseThrow(() -> new IllegalStateException(
                        "Depósito de origem não encontrado: " + movement.sourceWarehouseId()));
        WarehouseEntity destination = movement.destinationWarehouseId() == null
                ? null
                : warehouseRepository.findById(movement.destinationWarehouseId())
                        .orElseThrow(() -> new IllegalStateException(
                                "Depósito de destino não encontrado: "
                                        + movement.destinationWarehouseId()));

        StockMovementEntity entity = mapper.toEntity(movement, product, source, destination);
        return mapper.toDomain(repository.save(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<StockMovement> findPage(MovementFilter filter, PageRequest pageRequest) {
        org.springframework.data.domain.PageRequest springPageRequest =
                org.springframework.data.domain.PageRequest.of(
                        pageRequest.page(),
                        pageRequest.size(),
                        Sort.by(filter.oldestFirst() ? Direction.ASC : Direction.DESC, "occurredAt")
                                .and(Sort.by(filter.oldestFirst() ? Direction.ASC : Direction.DESC, "id")));
        Page<StockMovementEntity> page = repository.search(
                filter.sku() == null ? null : filter.sku().value(),
                filter.warehouseId(),
                filter.type() == null ? null : filter.type().name(),
                filter.occurredFrom(),
                filter.occurredTo(),
                springPageRequest);
        return new PageResult<>(
                page.getContent().stream().map(mapper::toDomain).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements());
    }
}
