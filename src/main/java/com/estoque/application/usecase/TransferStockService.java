package com.estoque.application.usecase;

import com.estoque.application.port.in.ResourceNotFoundException;
import com.estoque.application.port.in.TransferStockUseCase;
import com.estoque.application.port.out.ClockPort;
import com.estoque.application.port.out.ProductRepository;
import com.estoque.application.port.out.StockBalanceRepository;
import com.estoque.application.port.out.StockMovementRepository;
import com.estoque.application.port.out.TransactionPort;
import com.estoque.application.port.out.WarehouseRepository;
import com.estoque.domain.model.Product;
import com.estoque.domain.model.StockBalance;
import com.estoque.domain.model.StockMovement;
import com.estoque.domain.service.StockTransferService;
import com.estoque.domain.service.TransferResult;

import java.util.Objects;

public class TransferStockService implements TransferStockUseCase {

    private final ProductRepository productRepository;
    private final WarehouseRepository warehouseRepository;
    private final StockBalanceRepository stockBalanceRepository;
    private final StockMovementRepository stockMovementRepository;
    private final ClockPort clockPort;
    private final TransactionPort transactionPort;
    private final StockTransferService stockTransferService;

    public TransferStockService(
            ProductRepository productRepository,
            WarehouseRepository warehouseRepository,
            StockBalanceRepository stockBalanceRepository,
            StockMovementRepository stockMovementRepository,
            ClockPort clockPort,
            TransactionPort transactionPort,
            StockTransferService stockTransferService) {
        this.productRepository = Objects.requireNonNull(productRepository);
        this.warehouseRepository = Objects.requireNonNull(warehouseRepository);
        this.stockBalanceRepository = Objects.requireNonNull(stockBalanceRepository);
        this.stockMovementRepository = Objects.requireNonNull(stockMovementRepository);
        this.clockPort = Objects.requireNonNull(clockPort);
        this.transactionPort = Objects.requireNonNull(transactionPort);
        this.stockTransferService = Objects.requireNonNull(stockTransferService);
    }

    @Override
    public StockMovement execute(Command command) {
        Objects.requireNonNull(command, "Comando não pode ser nulo");
        return transactionPort.inTransaction(() -> {
            Product product = productRepository.findBySku(command.sku())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Produto", command.sku().value()));
            warehouseRepository.findById(command.sourceWarehouseId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Depósito de origem", String.valueOf(command.sourceWarehouseId())));
            warehouseRepository.findById(command.destinationWarehouseId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Depósito de destino", String.valueOf(command.destinationWarehouseId())));

            StockBalance source = stockBalanceRepository
                    .findBySkuAndWarehouse(command.sku(), command.sourceWarehouseId())
                    .orElseGet(() -> StockBalance.empty(product, command.sourceWarehouseId()));
            StockBalance destination = stockBalanceRepository
                    .findBySkuAndWarehouse(command.sku(), command.destinationWarehouseId())
                    .orElseGet(() -> StockBalance.empty(product, command.destinationWarehouseId()));
            TransferResult result = stockTransferService.transfer(
                    product,
                    source,
                    destination,
                    command.quantity(),
                    clockPort.now(),
                    command.responsible(),
                    command.reason());

            stockBalanceRepository.save(result.sourceBalance());
            stockBalanceRepository.save(result.destinationBalance());
            return stockMovementRepository.save(result.movement());
        });
    }
}
