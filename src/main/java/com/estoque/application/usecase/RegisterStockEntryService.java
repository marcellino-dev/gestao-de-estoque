package com.estoque.application.usecase;

import com.estoque.application.port.in.RegisterStockEntryUseCase;
import com.estoque.application.port.in.ResourceNotFoundException;
import com.estoque.application.port.out.ClockPort;
import com.estoque.application.port.out.ProductRepository;
import com.estoque.application.port.out.StockBalanceRepository;
import com.estoque.application.port.out.StockMovementRepository;
import com.estoque.application.port.out.TransactionPort;
import com.estoque.application.port.out.WarehouseRepository;
import com.estoque.domain.model.Product;
import com.estoque.domain.model.StockBalance;
import com.estoque.domain.model.StockMovement;

import java.util.Objects;

public class RegisterStockEntryService implements RegisterStockEntryUseCase {

    private final ProductRepository productRepository;
    private final WarehouseRepository warehouseRepository;
    private final StockBalanceRepository stockBalanceRepository;
    private final StockMovementRepository stockMovementRepository;
    private final ClockPort clockPort;
    private final TransactionPort transactionPort;

    public RegisterStockEntryService(
            ProductRepository productRepository,
            WarehouseRepository warehouseRepository,
            StockBalanceRepository stockBalanceRepository,
            StockMovementRepository stockMovementRepository,
            ClockPort clockPort,
            TransactionPort transactionPort) {
        this.productRepository = Objects.requireNonNull(productRepository);
        this.warehouseRepository = Objects.requireNonNull(warehouseRepository);
        this.stockBalanceRepository = Objects.requireNonNull(stockBalanceRepository);
        this.stockMovementRepository = Objects.requireNonNull(stockMovementRepository);
        this.clockPort = Objects.requireNonNull(clockPort);
        this.transactionPort = Objects.requireNonNull(transactionPort);
    }

    @Override
    public StockMovement execute(Command command) {
        Objects.requireNonNull(command, "Comando não pode ser nulo");
        return transactionPort.inTransaction(() -> {
            Product product = productRepository.findBySku(command.sku())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Produto", command.sku().value()));
            warehouseRepository.findById(command.warehouseId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Depósito", String.valueOf(command.warehouseId())));

            StockBalance current = stockBalanceRepository
                    .findBySkuAndWarehouse(command.sku(), command.warehouseId())
                    .orElseGet(() -> StockBalance.empty(product, command.warehouseId()));
            StockMovement movement = StockMovement.entry(
                    command.sku(),
                    command.warehouseId(),
                    command.quantity(),
                    clockPort.now(),
                    command.responsible(),
                    command.reason(),
                    command.unitCost());
            StockBalance updated = current.apply(product, movement);

            stockBalanceRepository.save(updated);
            return stockMovementRepository.save(movement);
        });
    }
}
