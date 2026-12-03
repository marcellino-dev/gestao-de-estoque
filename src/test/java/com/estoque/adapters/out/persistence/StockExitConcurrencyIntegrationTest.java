package com.estoque.adapters.out.persistence;

import com.estoque.application.port.in.RegisterStockEntryUseCase;
import com.estoque.application.port.in.RegisterStockExitUseCase;
import com.estoque.application.port.in.ResourceConflictException;
import com.estoque.application.port.out.MovementFilter;
import com.estoque.application.port.out.PageRequest;
import com.estoque.application.port.out.PageResult;
import com.estoque.application.port.out.ProductRepository;
import com.estoque.application.port.out.StockBalanceRepository;
import com.estoque.application.port.out.StockMovementRepository;
import com.estoque.application.port.out.WarehouseRepository;
import com.estoque.domain.exception.InsufficientStockException;
import com.estoque.domain.model.Money;
import com.estoque.domain.model.Product;
import com.estoque.domain.model.Quantity;
import com.estoque.domain.model.Sku;
import com.estoque.domain.model.StockBalance;
import com.estoque.domain.model.StockMovement;
import com.estoque.domain.model.UnitOfMeasure;
import com.estoque.domain.model.Warehouse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class StockExitConcurrencyIntegrationTest {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:17-alpine")
                    .withDatabaseName("estoque_concurrency_it")
                    .withUsername("estoque")
                    .withPassword("estoque");

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add(
                "security.jwt.secret",
                () -> "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=");
    }

    @Autowired
    private RegisterStockEntryUseCase registerStockEntry;

    @Autowired
    private RegisterStockExitUseCase registerStockExit;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private WarehouseRepository warehouseRepository;

    @Autowired
    private StockBalanceRepository stockBalanceRepository;

    @Autowired
    private StockMovementRepository stockMovementRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void saidasConcorrentesNuncaGeramSaldoNegativoNemDivergenciaNoHistorico() throws Exception {
        String skuValue = "RACE-" + UUID.randomUUID().toString().substring(0, 8);
        Product product = Product.create(
                new Sku(skuValue), "Produto concorrente", "Categoria",
                UnitOfMeasure.UNIT, Quantity.zero());
        Warehouse warehouse = Warehouse.create("WH-IT", "Depósito concorrente", "Loja");
        productRepository.save(product);
        warehouseRepository.save(warehouse);
        registerStockEntry.execute(new RegisterStockEntryUseCase.Command(
                product.sku(),
                warehouse.id(),
                Quantity.of("10"),
                Money.of("2.50"),
                "admin",
                "Estoque inicial"));

        int workerCount = 12;
        ExecutorService executor = Executors.newFixedThreadPool(workerCount);
        CountDownLatch ready = new CountDownLatch(workerCount);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> attempts = new ArrayList<>();
        try {
            for (int index = 0; index < workerCount; index++) {
                attempts.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    try {
                        registerStockExit.execute(new RegisterStockExitUseCase.Command(
                                product.sku(),
                                warehouse.id(),
                                Quantity.of("2"),
                                "operador",
                                "Saída concorrente"));
                        return true;
                    } catch (InsufficientStockException | ResourceConflictException expected) {
                        return false;
                    }
                }));
            }
            ready.await();
            start.countDown();

            long successfulExits = 0;
            for (Future<Boolean> attempt : attempts) {
                if (attempt.get()) {
                    successfulExits++;
                }
            }

            StockBalance finalBalance = stockBalanceRepository
                    .findBySkuAndWarehouse(product.sku(), warehouse.id())
                    .orElseThrow();
            PageResult<StockMovement> movements = stockMovementRepository.findPage(
                    new MovementFilter(product.sku(), warehouse.id(), null, null, null),
                    new PageRequest(0, 100));
            long recordedExits = movements.content().stream()
                    .filter(movement -> movement.type() == StockMovement.Type.EXIT)
                    .count();
            long recordedEntries = movements.content().stream()
                    .filter(movement -> movement.type() == StockMovement.Type.ENTRY)
                    .count();
            java.math.BigDecimal historyQuantity = movements.content().stream()
                    .map(movement -> movement.type() == StockMovement.Type.ENTRY
                            ? movement.quantity().value()
                            : movement.quantity().value().negate())
                    .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
            java.math.BigDecimal persistedQuantity = jdbcTemplate.queryForObject(
                    """
                            SELECT quantity
                            FROM stock_balances
                            WHERE product_id = ? AND warehouse_id = ?
                            """,
                    java.math.BigDecimal.class,
                    product.id(),
                    warehouse.id());

            assertTrue(successfulExits <= 5, "Não pode haver mais saídas que o estoque disponível");
            assertEquals(successfulExits, recordedExits);
            assertEquals(1, recordedEntries);
            assertEquals(1 + successfulExits, movements.totalElements());
            assertEquals(0, persistedQuantity.compareTo(finalBalance.quantity().value()));
            assertEquals(0, historyQuantity.compareTo(persistedQuantity));
            assertTrue(persistedQuantity.signum() >= 0);
        } finally {
            executor.shutdownNow();
        }
    }
}
