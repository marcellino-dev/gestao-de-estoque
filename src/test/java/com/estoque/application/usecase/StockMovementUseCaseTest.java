package com.estoque.application.usecase;

import com.estoque.application.port.in.RegisterInventoryAdjustmentUseCase;
import com.estoque.application.port.in.RegisterStockEntryUseCase;
import com.estoque.application.port.in.RegisterStockExitUseCase;
import com.estoque.application.port.in.ResourceNotFoundException;
import com.estoque.application.port.in.TransferStockUseCase;
import com.estoque.application.port.out.ClockPort;
import com.estoque.application.port.out.ProductRepository;
import com.estoque.application.port.out.StockBalanceRepository;
import com.estoque.application.port.out.StockMovementRepository;
import com.estoque.application.port.out.TransactionPort;
import com.estoque.application.port.out.WarehouseRepository;
import com.estoque.domain.exception.InactiveProductException;
import com.estoque.domain.exception.InsufficientStockException;
import com.estoque.domain.exception.InvalidMovementException;
import com.estoque.domain.model.Money;
import com.estoque.domain.model.Product;
import com.estoque.domain.model.Quantity;
import com.estoque.domain.model.Sku;
import com.estoque.domain.model.StockBalance;
import com.estoque.domain.model.StockMovement;
import com.estoque.domain.model.UnitOfMeasure;
import com.estoque.domain.model.Warehouse;
import com.estoque.domain.service.StockTransferService;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StockMovementUseCaseTest {

    private static final Instant NOW = Instant.parse("2026-02-01T10:00:00Z");
    private static final Sku SKU = new Sku("ITEM-1");
    private static final UUID SOURCE_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID DESTINATION_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");

    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final WarehouseRepository warehouseRepository = mock(WarehouseRepository.class);
    private final StockBalanceRepository stockBalanceRepository = mock(StockBalanceRepository.class);
    private final StockMovementRepository stockMovementRepository = mock(StockMovementRepository.class);
    private final ClockPort clockPort = () -> NOW;
    private final TransactionPort transactionPort = new DirectTransactionPort();
    private final Product product = Product.create(
            SKU, "Item", "Categoria", UnitOfMeasure.UNIT, Quantity.of("0"));

    @Test
    void deveRegistrarEntradaAtualizandoSaldoEHistoricoNaMesmaTransacao() {
        stubProductAndWarehouses(product);
        when(stockBalanceRepository.findBySkuAndWarehouse(SKU, SOURCE_ID)).thenReturn(Optional.empty());
        when(stockBalanceRepository.save(any(StockBalance.class))).thenAnswer(i -> i.getArgument(0));
        when(stockMovementRepository.save(any(StockMovement.class))).thenAnswer(i -> i.getArgument(0));
        RegisterStockEntryService service = entryService();

        StockMovement saved = service.execute(new RegisterStockEntryUseCase.Command(
                SKU, SOURCE_ID, Quantity.of("5"), Money.of("2.50"), "operador", "Recebimento"));

        assertEquals(StockMovement.Type.ENTRY, saved.type());
        verify(stockBalanceRepository).save(org.mockito.ArgumentMatchers.argThat(
                balance -> balance.quantity().equals(Quantity.of("5"))));
        verify(stockMovementRepository).save(saved);
    }

    @Test
    void deveFalharQuandoProdutoNaoExisteSemPersistirMovimentacao() {
        when(productRepository.findBySku(SKU)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> entryService().execute(
                new RegisterStockEntryUseCase.Command(
                        SKU, SOURCE_ID, Quantity.of("1"), Money.of("1"), "operador", "Compra")));

        verify(stockBalanceRepository, never()).save(any());
        verify(stockMovementRepository, never()).save(any());
    }

    @Test
    void deveImpedirEntradaParaProdutoInativo() {
        stubProductAndWarehouses(product.deactivate());
        when(stockBalanceRepository.findBySkuAndWarehouse(SKU, SOURCE_ID)).thenReturn(Optional.empty());

        assertThrows(InactiveProductException.class, () -> entryService().execute(
                new RegisterStockEntryUseCase.Command(
                        SKU, SOURCE_ID, Quantity.of("1"), Money.of("1"), "operador", "Compra")));

        verify(stockBalanceRepository, never()).save(any());
        verify(stockMovementRepository, never()).save(any());
    }

    @Test
    void deveImpedirSaidaQuandoSaldoForInsuficiente() {
        stubProductAndWarehouses(product);
        when(stockBalanceRepository.findBySkuAndWarehouse(SKU, SOURCE_ID))
                .thenReturn(Optional.of(StockBalance.empty(product, SOURCE_ID)));

        assertThrows(InsufficientStockException.class, () -> exitService().execute(
                new RegisterStockExitUseCase.Command(
                        SKU, SOURCE_ID, Quantity.of("1"), "operador", "Venda")));

        verify(stockBalanceRepository, never()).save(any());
        verify(stockMovementRepository, never()).save(any());
    }

    @Test
    void deveRejeitarAjusteSemMotivo() {
        stubProductAndWarehouses(product);
        when(stockBalanceRepository.findBySkuAndWarehouse(SKU, SOURCE_ID))
                .thenReturn(Optional.of(StockBalance.empty(product, SOURCE_ID)));

        assertThrows(InvalidMovementException.class, () -> adjustmentService().execute(
                new RegisterInventoryAdjustmentUseCase.Command(
                        SKU,
                        SOURCE_ID,
                        Quantity.of("1"),
                        StockMovement.AdjustmentDirection.INCREASE,
                        Money.of("1"),
                        "operador",
                        " ")));

        verify(stockBalanceRepository, never()).save(any());
        verify(stockMovementRepository, never()).save(any());
    }

    @Test
    void deveTransferirEntreDepositosRegistrandoMovimentacaoEAtualizandoDoisSaldos() {
        stubProductAndWarehouses(product);
        StockBalance source = StockBalance.empty(product, SOURCE_ID)
                .apply(product, StockMovement.entry(
                        SKU, SOURCE_ID, Quantity.of("5"), NOW, "operador", "Compra", Money.of("2")));
        when(stockBalanceRepository.findBySkuAndWarehouse(SKU, SOURCE_ID))
                .thenReturn(Optional.of(source));
        when(stockBalanceRepository.findBySkuAndWarehouse(SKU, DESTINATION_ID))
                .thenReturn(Optional.empty());
        when(stockBalanceRepository.save(any(StockBalance.class))).thenAnswer(i -> i.getArgument(0));
        when(stockMovementRepository.save(any(StockMovement.class))).thenAnswer(i -> i.getArgument(0));
        TransferStockService service = new TransferStockService(
                productRepository,
                warehouseRepository,
                stockBalanceRepository,
                stockMovementRepository,
                clockPort,
                transactionPort,
                new StockTransferService());

        StockMovement movement = service.execute(new TransferStockUseCase.Command(
                SKU, SOURCE_ID, DESTINATION_ID, Quantity.of("2"), "operador", "Reposição"));

        assertEquals(StockMovement.Type.TRANSFER, movement.type());
        verify(stockBalanceRepository, times(2)).save(any(StockBalance.class));
        verify(stockMovementRepository).save(movement);
    }

    @Test
    void deveValidarAmbosOsDepositosAntesDaTransferencia() {
        when(productRepository.findBySku(SKU)).thenReturn(Optional.of(product));
        when(warehouseRepository.findById(SOURCE_ID))
                .thenReturn(Optional.of(new Warehouse(SOURCE_ID, "Origem", "Loja")));
        when(warehouseRepository.findById(DESTINATION_ID)).thenReturn(Optional.empty());

        TransferStockService service = new TransferStockService(
                productRepository,
                warehouseRepository,
                stockBalanceRepository,
                stockMovementRepository,
                clockPort,
                transactionPort,
                new StockTransferService());

        assertThrows(ResourceNotFoundException.class, () -> service.execute(
                new TransferStockUseCase.Command(
                        SKU, SOURCE_ID, DESTINATION_ID, Quantity.of("1"), "operador", "Reposição")));
        verify(stockBalanceRepository, never()).save(any());
        verify(stockMovementRepository, never()).save(any());
    }

    private RegisterStockEntryService entryService() {
        return new RegisterStockEntryService(
                productRepository,
                warehouseRepository,
                stockBalanceRepository,
                stockMovementRepository,
                clockPort,
                transactionPort);
    }

    private RegisterStockExitService exitService() {
        return new RegisterStockExitService(
                productRepository,
                warehouseRepository,
                stockBalanceRepository,
                stockMovementRepository,
                clockPort,
                transactionPort);
    }

    private RegisterInventoryAdjustmentService adjustmentService() {
        return new RegisterInventoryAdjustmentService(
                productRepository,
                warehouseRepository,
                stockBalanceRepository,
                stockMovementRepository,
                clockPort,
                transactionPort);
    }

    private void stubProductAndWarehouses(Product foundProduct) {
        when(productRepository.findBySku(SKU)).thenReturn(Optional.of(foundProduct));
        when(warehouseRepository.findById(SOURCE_ID))
                .thenReturn(Optional.of(new Warehouse(SOURCE_ID, "Origem", "Loja")));
        when(warehouseRepository.findById(DESTINATION_ID))
                .thenReturn(Optional.of(new Warehouse(DESTINATION_ID, "Destino", "Loja")));
    }

    private static class DirectTransactionPort implements TransactionPort {

        @Override
        public <T> T inTransaction(Supplier<T> work) {
            return work.get();
        }
    }
}
