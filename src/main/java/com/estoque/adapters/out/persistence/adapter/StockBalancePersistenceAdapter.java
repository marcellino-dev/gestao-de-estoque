package com.estoque.adapters.out.persistence.adapter;

import com.estoque.adapters.out.persistence.entity.ProductEntity;
import com.estoque.adapters.out.persistence.entity.StockBalanceEntity;
import com.estoque.adapters.out.persistence.entity.WarehouseEntity;
import com.estoque.adapters.out.persistence.mapper.StockBalanceMapper;
import com.estoque.adapters.out.persistence.repository.ProductJpaRepository;
import com.estoque.adapters.out.persistence.repository.StockBalanceJpaRepository;
import com.estoque.adapters.out.persistence.repository.WarehouseJpaRepository;
import com.estoque.application.port.in.StockBalanceConflictException;
import com.estoque.application.port.out.StockBalanceRepository;
import com.estoque.domain.model.StockBalance;
import com.estoque.domain.model.Sku;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class StockBalancePersistenceAdapter implements StockBalanceRepository {

    private final StockBalanceJpaRepository repository;
    private final ProductJpaRepository productRepository;
    private final WarehouseJpaRepository warehouseRepository;
    private final StockBalanceMapper mapper;

    public StockBalancePersistenceAdapter(
            StockBalanceJpaRepository repository,
            ProductJpaRepository productRepository,
            WarehouseJpaRepository warehouseRepository,
            StockBalanceMapper mapper) {
        this.repository = repository;
        this.productRepository = productRepository;
        this.warehouseRepository = warehouseRepository;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<StockBalance> findBySkuAndWarehouse(Sku sku, UUID warehouseId) {
        return repository.findByProduct_SkuAndWarehouse_Id(sku.value(), warehouseId)
                .map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StockBalance> findAll() {
        return repository.findAll().stream().map(mapper::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<StockBalance> findAllBySku(Sku sku) {
        return repository.findAllByProduct_Sku(sku.value()).stream().map(mapper::toDomain).toList();
    }

    @Override
    @Transactional
    public StockBalance save(StockBalance balance) {
        ProductEntity product = productRepository.findBySku(balance.sku().value())
                .orElseThrow(() -> new IllegalStateException(
                        "Produto não encontrado para saldo " + balance.sku().value()));
        WarehouseEntity warehouse = warehouseRepository.findById(balance.warehouseId())
                .orElseThrow(() -> new IllegalStateException(
                        "Depósito não encontrado para saldo " + balance.warehouseId()));

        StockBalanceEntity entity = repository
                .findByProduct_SkuAndWarehouse_Id(balance.sku().value(), balance.warehouseId())
                .map(existing -> {
                    existing.update(
                            balance.quantity().value(),
                            balance.averageUnitCost().amount());
                    return existing;
                })
                .orElseGet(() -> mapper.toEntity(balance, product, warehouse));
        try {
            return mapper.toDomain(repository.saveAndFlush(entity));
        } catch (ObjectOptimisticLockingFailureException exception) {
            throw new StockBalanceConflictException(
                    "Saldo foi alterado por outra operação", exception);
        }
    }
}
