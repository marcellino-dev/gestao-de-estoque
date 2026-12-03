package com.estoque.adapters.out.persistence.repository;

import com.estoque.adapters.out.persistence.entity.StockBalanceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StockBalanceJpaRepository extends JpaRepository<StockBalanceEntity, UUID> {

    Optional<StockBalanceEntity> findByProduct_SkuAndWarehouse_Id(String sku, UUID warehouseId);

    List<StockBalanceEntity> findAllByProduct_Sku(String sku);
}
