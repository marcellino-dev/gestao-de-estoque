package com.estoque.application.usecase;

import com.estoque.application.port.in.GetMovementStatementUseCase;
import com.estoque.application.port.in.GetStockBalanceUseCase;
import com.estoque.application.port.in.ResourceNotFoundException;
import com.estoque.application.port.out.MovementFilter;
import com.estoque.application.port.out.PageRequest;
import com.estoque.application.port.out.PageResult;
import com.estoque.application.port.out.ProductRepository;
import com.estoque.application.port.out.StockBalanceRepository;
import com.estoque.application.port.out.StockMovementRepository;
import com.estoque.application.port.out.WarehouseRepository;
import com.estoque.domain.model.Money;
import com.estoque.domain.model.Product;
import com.estoque.domain.model.Quantity;
import com.estoque.domain.model.ReplenishmentItem;
import com.estoque.domain.model.Sku;
import com.estoque.domain.model.StockBalance;
import com.estoque.domain.model.StockMovement;
import com.estoque.domain.model.UnitOfMeasure;
import com.estoque.domain.model.Warehouse;
import com.estoque.domain.service.InventorySummaryService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InventoryQueryUseCaseTest {

    private static final UUID WAREHOUSE_ID = UUID.randomUUID();
    private static final Sku SKU = new Sku("ITEM-1");
    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final WarehouseRepository warehouseRepository = mock(WarehouseRepository.class);
    private final StockBalanceRepository stockBalanceRepository = mock(StockBalanceRepository.class);
    private final StockMovementRepository stockMovementRepository = mock(StockMovementRepository.class);
    private final Product product = Product.create(
            SKU, "Item", "Categoria", UnitOfMeasure.UNIT, Quantity.of("5"));

    @Test
    void deveRetornarSaldoZeroQuandoProdutoEDepositoExistemSemMovimentacoes() {
        when(productRepository.findBySku(SKU)).thenReturn(Optional.of(product));
        when(warehouseRepository.findById(WAREHOUSE_ID))
                .thenReturn(Optional.of(new Warehouse(WAREHOUSE_ID, "WH-01", "Loja", "Endereço")));
        when(stockBalanceRepository.findBySkuAndWarehouse(SKU, WAREHOUSE_ID))
                .thenReturn(Optional.empty());

        StockBalance balance = new GetStockBalanceService(
                productRepository, warehouseRepository, stockBalanceRepository)
                .execute(new GetStockBalanceUseCase.Query("item-1", WAREHOUSE_ID));

        assertEquals(Quantity.zero(), balance.quantity());
        assertEquals(Money.zero(), balance.averageUnitCost());
    }

    @Test
    void deveRejeitarConsultaDeSaldoParaProdutoInexistente() {
        when(productRepository.findBySku(SKU)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> new GetStockBalanceService(
                productRepository, warehouseRepository, stockBalanceRepository)
                .execute(new GetStockBalanceUseCase.Query("ITEM-1", WAREHOUSE_ID)));
    }

    @Test
    void deveEncaminharFiltrosEPaginacaoAoRepositorioDoExtrato() {
        PageRequest pageRequest = new PageRequest(1, 10);
        GetMovementStatementUseCase.Query query = new GetMovementStatementUseCase.Query(
                SKU,
                WAREHOUSE_ID,
                StockMovement.Type.EXIT,
                Instant.parse("2026-01-01T00:00:00Z"),
                Instant.parse("2026-01-31T23:59:59Z"),
                pageRequest);
        PageResult<StockMovement> expected = new PageResult<>(List.of(), 1, 10, 0);
        when(productRepository.findBySku(SKU)).thenReturn(Optional.of(product));
        when(warehouseRepository.findById(WAREHOUSE_ID))
                .thenReturn(Optional.of(new Warehouse(WAREHOUSE_ID, "WH-01", "Loja", "Endereço")));
        when(stockMovementRepository.findPage(any(MovementFilter.class), any(PageRequest.class)))
                .thenReturn(expected);

        PageResult<StockMovement> result = new GetMovementStatementService(
                productRepository, warehouseRepository, stockMovementRepository).execute(query);

        assertEquals(expected, result);
        verify(stockMovementRepository).findPage(
                new MovementFilter(
                        SKU,
                        WAREHOUSE_ID,
                        StockMovement.Type.EXIT,
                        query.occurredFrom(),
                        query.occurredTo()),
                pageRequest);
    }

    @Test
    void deveListarProdutosAbaixoDoMinimoSomandoSaldosDeDepositos() {
        UUID secondWarehouseId = UUID.randomUUID();
        when(productRepository.findAll()).thenReturn(List.of(product));
        when(stockBalanceRepository.findAll()).thenReturn(List.of(
                new StockBalance(SKU, WAREHOUSE_ID, Quantity.of("2"), Money.of("1")),
                new StockBalance(SKU, secondWarehouseId, Quantity.of("2"), Money.of("1"))));

        List<ReplenishmentItem> products = new ListReplenishmentProductsService(
                productRepository,
                stockBalanceRepository,
                new InventorySummaryService()).execute();

        assertEquals(1, products.size());
        assertEquals(product, products.getFirst().product());
        assertEquals(Quantity.of("4"), products.getFirst().currentStock());
        assertEquals(Quantity.of("1"), products.getFirst().shortage());
    }

    @Test
    void deveListarTodosOsProdutosCadastrados() {
        when(productRepository.findAll()).thenReturn(List.of(product));

        List<Product> products = new ListProductsService(productRepository).execute();

        assertEquals(List.of(product), products);
    }

    @Test
    void deveCalcularValorTotalDoEstoqueComCustoMedio() {
        when(stockBalanceRepository.findAll()).thenReturn(List.of(
                new StockBalance(SKU, WAREHOUSE_ID, Quantity.of("2"), Money.of("3.25")),
                new StockBalance(
                        new Sku("ITEM-2"), UUID.randomUUID(), Quantity.of("1"), Money.of("5"))));

        Money value = new GetInventoryValueService(
                stockBalanceRepository, new InventorySummaryService()).execute();

        assertEquals(new BigDecimal("11.50"), value.amount());
    }
}
