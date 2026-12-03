package com.estoque.adapters.in.rest;

import com.estoque.application.port.in.ActivateProductUseCase;
import com.estoque.application.port.in.DeactivateProductUseCase;
import com.estoque.application.port.in.GetInventoryValueUseCase;
import com.estoque.application.port.in.GetMovementStatementUseCase;
import com.estoque.application.port.in.GetStockBalanceUseCase;
import com.estoque.application.port.in.ListProductsUseCase;
import com.estoque.application.port.in.ListReplenishmentProductsUseCase;
import com.estoque.application.port.in.ListSuppliersUseCase;
import com.estoque.application.port.in.ListWarehousesUseCase;
import com.estoque.application.port.in.ListStockBalancesUseCase;
import com.estoque.application.port.in.RegisterInventoryAdjustmentUseCase;
import com.estoque.application.port.in.RegisterProductUseCase;
import com.estoque.application.port.in.RegisterStockEntryUseCase;
import com.estoque.application.port.in.RegisterStockExitUseCase;
import com.estoque.application.port.in.RegisterSupplierUseCase;
import com.estoque.application.port.in.RegisterWarehouseUseCase;
import com.estoque.application.port.in.ResolverProdutoPorCodigoLidoUseCase;
import com.estoque.application.port.in.CodigoBarrasDuplicadoException;
import com.estoque.application.port.in.ResourceConflictException;
import com.estoque.application.port.in.ResourceNotFoundException;
import com.estoque.application.port.in.ProdutoNaoEncontradoException;
import com.estoque.application.port.in.TransferStockUseCase;
import com.estoque.application.port.in.UpdateProductUseCase;
import com.estoque.application.port.out.PageResult;
import com.estoque.domain.exception.InsufficientStockException;
import com.estoque.domain.model.Money;
import com.estoque.domain.model.CodigoBarras;
import com.estoque.domain.model.CodigoLido;
import com.estoque.domain.model.Cnpj;
import com.estoque.domain.model.Product;
import com.estoque.domain.model.Quantity;
import com.estoque.domain.model.Sku;
import com.estoque.domain.model.StockMovement;
import com.estoque.domain.model.StockBalance;
import com.estoque.domain.model.UnitOfMeasure;
import com.estoque.domain.model.Supplier;
import com.estoque.domain.model.Warehouse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import com.estoque.infrastructure.security.SecurityConfiguration;
import com.estoque.infrastructure.security.SecurityProblemHandler;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        ProductController.class,
        CatalogController.class,
        StockController.class
})
@AutoConfigureMockMvc(addFilters = false)
@Import({SecurityConfiguration.class, SecurityProblemHandler.class})
@TestPropertySource(properties = {
        "security.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "security.jwt.expiration-ms=3600000"
})
class RestApiTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private RegisterProductUseCase registerProduct;

    @MockitoBean
    private UpdateProductUseCase updateProduct;

    @MockitoBean
    private ActivateProductUseCase activateProduct;

    @MockitoBean
    private DeactivateProductUseCase deactivateProduct;

    @MockitoBean
    private ListProductsUseCase listProducts;

    @MockitoBean
    private ListReplenishmentProductsUseCase listReplenishmentProducts;

    @MockitoBean
    private ListSuppliersUseCase listSuppliers;

    @MockitoBean
    private ListWarehousesUseCase listWarehouses;

    @MockitoBean
    private ListStockBalancesUseCase listStockBalances;

    @MockitoBean
    private RegisterSupplierUseCase registerSupplier;

    @MockitoBean
    private RegisterWarehouseUseCase registerWarehouse;

    @MockitoBean
    private RegisterStockEntryUseCase registerStockEntry;

    @MockitoBean
    private RegisterStockExitUseCase registerStockExit;

    @MockitoBean
    private RegisterInventoryAdjustmentUseCase registerInventoryAdjustment;

    @MockitoBean
    private TransferStockUseCase transferStock;

    @MockitoBean
    private GetStockBalanceUseCase getStockBalance;

    @MockitoBean
    private GetMovementStatementUseCase getMovementStatement;

    @MockitoBean
    private GetInventoryValueUseCase getInventoryValue;

    @MockitoBean
    private ResolverProdutoPorCodigoLidoUseCase resolverProdutoPorCodigoLido;

    @Test
    void deveCadastrarProdutoEDecodificarDtoSemExporDominio() throws Exception {
        Product product = Product.create(
                new Sku("SKU-1"),
                "Café",
                "Mercearia",
                UnitOfMeasure.PACKAGE,
                Quantity.of("5"),
                new CodigoBarras("4006381333931"));
        when(registerProduct.execute(any())).thenReturn(product);

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku": "SKU-1",
                                  "name": "Café",
                                  "category": "Mercearia",
                                  "unit": "PACKAGE",
                                  "minimumStock": 5,
                                  "codigoBarras": "4006381333931"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(product.id().toString()))
                .andExpect(jsonPath("$.sku").value("SKU-1"))
                .andExpect(jsonPath("$.codigoBarras").value("4006381333931"))
                .andExpect(jsonPath("$.minimumStock").value(5))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void deveRejeitarCodigoDeBarrasInvalidoNoCadastroComCodigoEstavel() throws Exception {
        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku": "SKU-INVALID",
                                  "name": "Produto",
                                  "category": "Categoria",
                                  "unit": "UNIT",
                                  "minimumStock": 0,
                                  "codigoBarras": "4006381333932"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CODIGO_BARRAS_INVALIDO"));
    }

    @Test
    void deveRejeitarCodigoDeBarrasDuplicadoComConflict() throws Exception {
        when(registerProduct.execute(any()))
                .thenThrow(new CodigoBarrasDuplicadoException("4006381333931"));

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku": "SKU-DUPLICADO",
                                  "name": "Produto",
                                  "category": "Categoria",
                                  "unit": "UNIT",
                                  "minimumStock": 0,
                                  "codigoBarras": "4006381333931"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CODIGO_BARRAS_DUPLICADO"));
    }

    @Test
    void deveListarProdutosComoDtos() throws Exception {
        Product product = Product.create(
                new Sku("SKU-1"), "Café", "Mercearia", UnitOfMeasure.PACKAGE, Quantity.zero());
        when(listProducts.execute()).thenReturn(List.of(product));

        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sku").value("SKU-1"))
                .andExpect(jsonPath("$[0].name").value("Café"));
    }

    @Test
    void deveResolverProdutoEscaneadoEManterCaracteresEspeciaisDoQrCode() throws Exception {
        String scannedCode = "SKU/01?x=1&y=%2F";
        Product product = Product.create(
                new Sku("SKU-01"),
                "Café",
                "Mercearia",
                UnitOfMeasure.PACKAGE,
                Quantity.of("2"),
                new CodigoBarras("4006381333931"));
        StockBalance balance = new StockBalance(
                product.sku(),
                UUID.randomUUID(),
                Quantity.of("4"),
                Money.of("2.50"));
        when(resolverProdutoPorCodigoLido.execute(any()))
                .thenAnswer(invocation -> {
                    var query = invocation.<ResolverProdutoPorCodigoLidoUseCase.Query>getArgument(0);
                    assertEquals(scannedCode, query.codigoLido());
                    new CodigoLido(query.codigoLido());
                    return new ResolverProdutoPorCodigoLidoUseCase.Result(
                            product, Quantity.of("4"), List.of(balance));
                });

        mockMvc.perform(get("/api/v1/products/scan").param("codigo", scannedCode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.product.sku").value("SKU-01"))
                .andExpect(jsonPath("$.product.codigoBarras").value("4006381333931"))
                .andExpect(jsonPath("$.totalStock").value(4))
                .andExpect(jsonPath("$.stockByWarehouse[0].quantity").value(4));
    }

    @Test
    void deveRetornarProblemDetailParaCodigoLidoInvalidoOuProdutoNaoEncontrado() throws Exception {
        when(resolverProdutoPorCodigoLido.execute(any()))
                .thenAnswer(invocation -> {
                    var query = invocation.<ResolverProdutoPorCodigoLidoUseCase.Query>getArgument(0);
                    new CodigoLido(query.codigoLido());
                    throw new ProdutoNaoEncontradoException(query.codigoLido());
                });

        mockMvc.perform(get("/api/v1/products/scan").param("codigo", "NAO-EXISTE"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUTO_NAO_ENCONTRADO"));
        mockMvc.perform(get("/api/v1/products/scan").param("codigo", "X".repeat(65)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CODIGO_BARRAS_INVALIDO"));
    }

    @Test
    void deveCadastrarFornecedorComCnpjValidadoNoDominio() throws Exception {
        when(registerSupplier.execute(any())).thenAnswer(invocation -> {
            var command = invocation.<com.estoque.application.port.in.RegisterSupplierUseCase.Command>getArgument(0);
            return Supplier.create(command.name(), command.cnpj());
        });

        mockMvc.perform(post("/api/v1/suppliers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Fornecedor A",
                                  "cnpj": "11.222.333/0001-81"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cnpj").value("11222333000181"));
    }

    @Test
    void deveRejeitarCnpjInvalidoNoCadastroDeFornecedor() throws Exception {
        mockMvc.perform(post("/api/v1/suppliers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Fornecedor inválido",
                                  "cnpj": "11.222.333/0001-80"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Requisição inválida"));
    }

    @Test
    void deveListarDepositosComCodigoEFornecedorComCnpj() throws Exception {
        when(listWarehouses.execute()).thenReturn(List.of(
                Warehouse.create("WH-01", "Principal", "Loja")));
        when(listSuppliers.execute()).thenReturn(List.of(
                Supplier.create("Fornecedor A", new Cnpj("11.222.333/0001-81"))));

        mockMvc.perform(get("/api/v1/warehouses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("WH-01"))
                .andExpect(jsonPath("$[0].name").value("Principal"));
        mockMvc.perform(get("/api/v1/suppliers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].cnpj").value("11222333000181"));
    }

    @Test
    void deveRetornarProblemDetailQuandoDtoForInvalido() throws Exception {
        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku": " ",
                                  "name": "",
                                  "category": "Mercearia",
                                  "unit": "PACKAGE",
                                  "minimumStock": 5
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Requisição inválida"))
                .andExpect(jsonPath("$.errors").isArray());
    }

    @Test
    void deveMapearConflitoDeCadastroParaConflict() throws Exception {
        when(registerProduct.execute(any()))
                .thenThrow(new ResourceConflictException("SKU já cadastrado"));

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku": "SKU-1",
                                  "name": "Café",
                                  "category": "Mercearia",
                                  "unit": "PACKAGE",
                                  "minimumStock": 5
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflito"));
    }

    @Test
    void deveMapearSaldoInsuficienteParaUnprocessableEntity() throws Exception {
        when(registerStockExit.execute(any())).thenThrow(new InsufficientStockException());

        mockMvc.perform(post("/api/v1/stock-movements/exits")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku": "SKU-1",
                                  "warehouseId": "30c66dfd-74b5-48a5-b865-eef724c9c120",
                                  "quantity": 2,
                                  "responsible": "operador",
                                  "reason": "Venda"
                                }
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.title").value("Regra de negócio violada"));
    }

    @Test
    void deveMapearRecursoInexistenteParaNotFound() throws Exception {
        UUID warehouseId = UUID.randomUUID();
        when(getStockBalance.execute(any()))
                .thenThrow(new ResourceNotFoundException("Saldo", "SKU-1"));

        mockMvc.perform(get("/api/v1/stock-balances")
                        .param("sku", "SKU-1")
                        .param("warehouseId", warehouseId.toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Recurso não encontrado"));
    }

    @Test
    void deveRetornarExtratoComMetadadosDePaginacao() throws Exception {
        StockMovement movement = StockMovement.entry(
                new Sku("SKU-1"),
                UUID.randomUUID(),
                Quantity.of("3"),
                Instant.parse("2026-01-02T03:04:05Z"),
                "operador",
                "Recebimento",
                Money.of("2.50"));
        when(getMovementStatement.execute(any()))
                .thenReturn(new PageResult<>(List.of(movement), 1, 10, 11));

        mockMvc.perform(get("/api/v1/stock-movements")
                        .param("sku", "SKU-1")
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(11))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content[0].type").value("ENTRY"));
    }

    @Test
    void deveRejeitarFiltroDeSkuVazioNoExtrato() throws Exception {
        mockMvc.perform(get("/api/v1/stock-movements").param("sku", " "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Requisição inválida"));
    }
}
