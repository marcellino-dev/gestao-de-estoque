package com.estoque.adapters.out.persistence;

import com.estoque.application.port.in.ResourceConflictException;
import com.estoque.application.port.in.CodigoBarrasDuplicadoException;
import com.estoque.application.port.out.PageRequest;
import com.estoque.application.port.out.PageResult;
import com.estoque.application.port.out.ProductRepository;
import com.estoque.application.port.out.StockBalanceRepository;
import com.estoque.application.port.out.StockMovementRepository;
import com.estoque.application.port.out.SupplierRepository;
import com.estoque.application.port.out.WarehouseRepository;
import com.estoque.application.port.out.MovementFilter;
import com.estoque.domain.model.Money;
import com.estoque.domain.model.CodigoBarras;
import com.estoque.domain.model.Cnpj;
import com.estoque.domain.model.Product;
import com.estoque.domain.model.Quantity;
import com.estoque.domain.model.Sku;
import com.estoque.domain.model.StockBalance;
import com.estoque.domain.model.StockMovement;
import com.estoque.domain.model.Supplier;
import com.estoque.domain.model.UnitOfMeasure;
import com.estoque.domain.model.Warehouse;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.hibernate.exception.ConstraintViolationException;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class PersistenceAdapterIntegrationTest {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:17-alpine")
                    .withDatabaseName("estoque_it")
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
    private ProductRepository productRepository;

    @Autowired
    private SupplierRepository supplierRepository;

    @Autowired
    private WarehouseRepository warehouseRepository;

    @Autowired
    private StockBalanceRepository stockBalanceRepository;

    @Autowired
    private StockMovementRepository stockMovementRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private Flyway flyway;

    @Test
    @Transactional
    void deveExecutarMigrationLimpaEValidarSchema() {
        flyway.validate();

        assertEquals(4, flyway.info().applied().length);
        assertEquals("4", flyway.info().current().getVersion().getVersion());
    }

    @Test
    @Transactional
    void deveMapearCadastrosSaldoVersaoEMovimentacao() {
        Product product = product("COFFEE-1");
        Warehouse warehouse = warehouse("Principal");
        Supplier supplier = supplierRepository.save(
                Supplier.create("Fornecedor A", new Cnpj("11.222.333/0001-81")));
        Product savedProduct = productRepository.save(product);
        Warehouse savedWarehouse = warehouseRepository.save(warehouse);

        assertEquals(product, productRepository.findBySku(product.sku()).orElseThrow());
        assertEquals(warehouse, warehouseRepository.findById(warehouse.id()).orElseThrow());
        assertEquals(warehouse.code(), warehouseRepository.findAll().getFirst().code());
        assertEquals(supplier, supplierRepository.findAll().getFirst());

        StockBalance firstBalance = new StockBalance(
                product.sku(), warehouse.id(), Quantity.of("4"), Money.of("2.50"));
        stockBalanceRepository.save(firstBalance);
        entityManager.flush();
        StockBalance updatedBalance = new StockBalance(
                product.sku(), warehouse.id(), Quantity.of("7"), Money.of("3.00"));
        stockBalanceRepository.save(updatedBalance);
        entityManager.flush();

        StockBalance mappedBalance = stockBalanceRepository
                .findBySkuAndWarehouse(product.sku(), warehouse.id()).orElseThrow();
        Long version = jdbcTemplate.queryForObject(
                "select version from stock_balances where product_id = ? and warehouse_id = ?",
                Long.class,
                savedProduct.id(),
                savedWarehouse.id());
        assertEquals(updatedBalance, mappedBalance);
        assertEquals(1L, version);

        StockMovement movement = StockMovement.entry(
                product.sku(),
                warehouse.id(),
                Quantity.of("4"),
                Instant.parse("2026-05-01T10:00:00Z"),
                "operador",
                "Recebimento",
                Money.of("2.50"));
        StockMovement savedMovement = stockMovementRepository.save(movement);

        assertEquals(movement.id(), savedMovement.id());
        assertEquals(movement.type(), savedMovement.type());
        assertEquals(movement.quantity(), savedMovement.quantity());
        assertEquals(movement.unitCost(), savedMovement.unitCost());
    }

    @Test
    @Transactional
    void deveAplicarFiltrosEPaginacaoNoExtratoIncluindoDepositoDeDestino() {
        Product product = product("FILTER-1");
        Product otherProduct = product("FILTER-2");
        Warehouse source = warehouse("Origem");
        Warehouse destination = warehouse("Destino");
        productRepository.save(product);
        productRepository.save(otherProduct);
        warehouseRepository.save(source);
        warehouseRepository.save(destination);

        StockMovement first = entry(product, source, "2026-05-01T10:00:00Z");
        StockMovement second = entry(product, source, "2026-05-02T10:00:00Z");
        stockMovementRepository.save(first);
        stockMovementRepository.save(second);
        stockMovementRepository.save(entry(otherProduct, source, "2026-05-02T11:00:00Z"));
        stockMovementRepository.save(StockMovement.transfer(
                product.sku(),
                source.id(),
                destination.id(),
                Quantity.of("1"),
                Instant.parse("2026-05-03T10:00:00Z"),
                "operador",
                "Remanejamento",
                Money.of("2.00")));

        MovementFilter filter = new MovementFilter(
                product.sku(),
                destination.id(),
                StockMovement.Type.TRANSFER,
                Instant.parse("2026-05-01T00:00:00Z"),
                Instant.parse("2026-05-04T00:00:00Z"));
        PageResult<StockMovement> result = stockMovementRepository.findPage(
                filter, new PageRequest(0, 10));

        assertEquals(1, result.totalElements());
        assertEquals(StockMovement.Type.TRANSFER, result.content().getFirst().type());
        assertEquals(destination.id(), result.content().getFirst().destinationWarehouseId());

        PageResult<StockMovement> allMovements = stockMovementRepository.findPage(
                new MovementFilter(null, null, null, null, null),
                new PageRequest(0, 10));
        assertEquals(4, allMovements.totalElements());

        PageResult<StockMovement> firstPage = stockMovementRepository.findPage(
                new MovementFilter(
                        product.sku(),
                        source.id(),
                        StockMovement.Type.ENTRY,
                        Instant.parse("2026-05-01T00:00:00Z"),
                        Instant.parse("2026-05-03T00:00:00Z")),
                new PageRequest(0, 1));
        PageResult<StockMovement> secondPage = stockMovementRepository.findPage(
                new MovementFilter(
                        product.sku(),
                        source.id(),
                        StockMovement.Type.ENTRY,
                        Instant.parse("2026-05-01T00:00:00Z"),
                        Instant.parse("2026-05-03T00:00:00Z")),
                new PageRequest(1, 1));

        assertEquals(2, firstPage.totalElements());
        assertEquals(2, firstPage.totalPages());
        assertEquals(second.id(), firstPage.content().getFirst().id());
        assertEquals(first.id(), secondPage.content().getFirst().id());

        PageResult<StockMovement> oldestFirst = stockMovementRepository.findPage(
                new MovementFilter(
                        product.sku(),
                        source.id(),
                        StockMovement.Type.ENTRY,
                        Instant.parse("2026-05-01T00:00:00Z"),
                        Instant.parse("2026-05-03T00:00:00Z"),
                        true),
                new PageRequest(0, 10));
        assertEquals(first.id(), oldestFirst.content().getFirst().id());
    }

    @Test
    @Transactional
    void deveImpedirDuplicidadeDeSkuNoBanco() {
        Product product = product("UNIQUE-1");
        productRepository.save(product);

        assertThrows(DataIntegrityViolationException.class, () -> {
            productRepository.save(Product.create(
                    product.sku(),
                    "Duplicado",
                    "Categoria",
                    UnitOfMeasure.UNIT,
                    Quantity.zero()));
            entityManager.flush();
        });
    }

    @Test
    @Transactional
    void devePersistirEBuscarProdutoPorCodigoDeBarras() {
        Product product = productWithBarcode("BARCODE-1", "4006381333931");

        productRepository.save(product);

        assertEquals(
                product,
                productRepository.findByCodigoBarras(new CodigoBarras("4006381333931"))
                        .orElseThrow());
    }

    @Test
    @Transactional
    void deveImpedirCodigoDeBarrasDuplicadoEManterNulosSemConflito() {
        productRepository.save(productWithBarcode("BARCODE-1", "4006381333931"));
        productRepository.save(product("NULL-1"));
        productRepository.save(product("NULL-2"));
        entityManager.flush();

        assertEquals(2, jdbcTemplate.queryForObject(
                "select count(*) from products where codigo_barras is null",
                Integer.class));
        assertThrows(CodigoBarrasDuplicadoException.class, () -> {
            productRepository.save(productWithBarcode("BARCODE-2", "4006381333931"));
            entityManager.flush();
        });
    }

    @Test
    @Transactional
    void deveImpedirDuplicidadeDeCnpjNoBanco() {
        supplierRepository.save(Supplier.create("Fornecedor A", new Cnpj("11222333000181")));

        assertThrows(ConstraintViolationException.class, () -> {
            supplierRepository.save(Supplier.create("Fornecedor B", new Cnpj("11222333000181")));
            entityManager.flush();
        });
    }

    @Test
    @Transactional
    void deveImpedirDuplicidadeDeCodigoDeDepositoNoBanco() {
        warehouseRepository.save(Warehouse.create("WH-UNIQUE", "Principal", "Loja"));

        assertThrows(ConstraintViolationException.class, () -> {
            warehouseRepository.save(Warehouse.create("WH-UNIQUE", "Secundário", "Loja"));
            entityManager.flush();
        });
    }

    @Test
    @Transactional
    void deveImpedirQuantidadeNegativaNoBanco() {
        Product product = product("NEGATIVE-1");
        Warehouse warehouse = warehouse("Principal");
        productRepository.save(product);
        warehouseRepository.save(warehouse);

        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
                """
                        insert into stock_balances
                            (id, product_id, warehouse_id, quantity, average_unit_cost, version)
                        values (?, ?, ?, ?, ?, ?)
                        """,
                UUID.randomUUID(),
                product.id(),
                warehouse.id(),
                new java.math.BigDecimal("-1"),
                new java.math.BigDecimal("0.00"),
                0L));
    }

    @Test
    @Transactional
    void deveImpedirSaldoComChaveEstrangeiraInexistente() {
        Warehouse warehouse = warehouse("Principal");
        warehouseRepository.save(warehouse);

        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
                """
                        insert into stock_balances
                            (id, product_id, warehouse_id, quantity, average_unit_cost, version)
                        values (?, ?, ?, ?, ?, ?)
                        """,
                UUID.randomUUID(),
                UUID.randomUUID(),
                warehouse.id(),
                new java.math.BigDecimal("1"),
                new java.math.BigDecimal("1.00"),
                0L));
    }

    @Test
    @Transactional
    void deveRejeitarTentativaDeSubstituirMovimentacaoImutavel() {
        Product product = product("IMMUTABLE-1");
        Warehouse warehouse = warehouse("Principal");
        productRepository.save(product);
        warehouseRepository.save(warehouse);
        StockMovement movement = entry(product, warehouse, "2026-05-01T10:00:00Z");
        stockMovementRepository.save(movement);

        assertThrows(ResourceConflictException.class, () -> stockMovementRepository.save(
                StockMovement.reconstitute(
                        movement.id(),
                        movement.type(),
                        movement.sku(),
                        movement.sourceWarehouseId(),
                        movement.destinationWarehouseId(),
                        movement.quantity(),
                        movement.occurredAt(),
                        movement.responsible(),
                        movement.reason(),
                        movement.unitCost(),
                        movement.adjustmentDirection())));
    }

    private Product product(String sku) {
        return Product.create(
                new Sku(sku),
                "Produto " + sku,
                "Categoria",
                UnitOfMeasure.UNIT,
                Quantity.of("2"));
    }

    private Product productWithBarcode(String sku, String codigoBarras) {
        Product product = product(sku);
        return product.definirCodigoBarras(new CodigoBarras(codigoBarras));
    }

    private Warehouse warehouse(String name) {
        return Warehouse.create("WH-" + name.replace(" ", "-"), name, "Loja");
    }

    private StockMovement entry(Product product, Warehouse warehouse, String occurredAt) {
        return StockMovement.entry(
                product.sku(),
                warehouse.id(),
                Quantity.of("1"),
                Instant.parse(occurredAt),
                "operador",
                "Recebimento",
                Money.of("2.00"));
    }
}
