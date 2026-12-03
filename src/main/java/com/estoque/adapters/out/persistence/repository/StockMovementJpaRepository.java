package com.estoque.adapters.out.persistence.repository;

import com.estoque.adapters.out.persistence.entity.StockMovementEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.UUID;

public interface StockMovementJpaRepository extends Repository<StockMovementEntity, UUID> {

    StockMovementEntity save(StockMovementEntity entity);

    boolean existsById(UUID id);

    @Query(
            value = """
                    select movement from StockMovementEntity movement
                    where movement.product.sku = coalesce(:sku, movement.product.sku)
                      and (movement.sourceWarehouse.id = coalesce(:warehouseId, movement.sourceWarehouse.id)
                           or movement.destinationWarehouse.id = coalesce(:warehouseId, movement.destinationWarehouse.id))
                      and movement.type = coalesce(:type, movement.type)
                      and movement.occurredAt >= coalesce(:occurredFrom, movement.occurredAt)
                      and movement.occurredAt <= coalesce(:occurredTo, movement.occurredAt)
                    """,
            countQuery = """
                    select count(movement) from StockMovementEntity movement
                    where movement.product.sku = coalesce(:sku, movement.product.sku)
                      and (movement.sourceWarehouse.id = coalesce(:warehouseId, movement.sourceWarehouse.id)
                           or movement.destinationWarehouse.id = coalesce(:warehouseId, movement.destinationWarehouse.id))
                      and movement.type = coalesce(:type, movement.type)
                      and movement.occurredAt >= coalesce(:occurredFrom, movement.occurredAt)
                      and movement.occurredAt <= coalesce(:occurredTo, movement.occurredAt)
                    """)
    Page<StockMovementEntity> search(
            @Param("sku") String sku,
            @Param("warehouseId") UUID warehouseId,
            @Param("type") String type,
            @Param("occurredFrom") Instant occurredFrom,
            @Param("occurredTo") Instant occurredTo,
            Pageable pageable);
}
