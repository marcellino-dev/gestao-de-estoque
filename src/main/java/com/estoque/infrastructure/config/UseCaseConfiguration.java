package com.estoque.infrastructure.config;

import com.estoque.application.port.in.ActivateProductUseCase;
import com.estoque.application.port.in.DeactivateProductUseCase;
import com.estoque.application.port.in.GetInventoryValueUseCase;
import com.estoque.application.port.in.GetMovementStatementUseCase;
import com.estoque.application.port.in.GetStockBalanceUseCase;
import com.estoque.application.port.in.ListProductsUseCase;
import com.estoque.application.port.in.ListSuppliersUseCase;
import com.estoque.application.port.in.ListWarehousesUseCase;
import com.estoque.application.port.in.ListStockBalancesUseCase;
import com.estoque.application.port.in.ListReplenishmentProductsUseCase;
import com.estoque.application.port.in.RegisterInventoryAdjustmentUseCase;
import com.estoque.application.port.in.RegisterProductUseCase;
import com.estoque.application.port.in.RegisterStockEntryUseCase;
import com.estoque.application.port.in.RegisterStockExitUseCase;
import com.estoque.application.port.in.RegisterSupplierUseCase;
import com.estoque.application.port.in.RegisterWarehouseUseCase;
import com.estoque.application.port.in.ResolverProdutoPorCodigoLidoUseCase;
import com.estoque.application.port.in.TransferStockUseCase;
import com.estoque.application.port.in.UpdateProductUseCase;
import com.estoque.application.port.out.ClockPort;
import com.estoque.application.port.out.ProductRepository;
import com.estoque.application.port.out.StockBalanceRepository;
import com.estoque.application.port.out.StockMovementRepository;
import com.estoque.application.port.out.SupplierRepository;
import com.estoque.application.port.out.TransactionPort;
import com.estoque.application.port.out.WarehouseRepository;
import com.estoque.application.usecase.ActivateProductService;
import com.estoque.application.usecase.DeactivateProductService;
import com.estoque.application.usecase.GetInventoryValueService;
import com.estoque.application.usecase.GetMovementStatementService;
import com.estoque.application.usecase.GetStockBalanceService;
import com.estoque.application.usecase.ListProductsService;
import com.estoque.application.usecase.ListSuppliersService;
import com.estoque.application.usecase.ListWarehousesService;
import com.estoque.application.usecase.ListStockBalancesService;
import com.estoque.application.usecase.ListReplenishmentProductsService;
import com.estoque.application.usecase.RegisterInventoryAdjustmentService;
import com.estoque.application.usecase.RegisterProductService;
import com.estoque.application.usecase.RegisterStockEntryService;
import com.estoque.application.usecase.RegisterStockExitService;
import com.estoque.application.usecase.RegisterSupplierService;
import com.estoque.application.usecase.RegisterWarehouseService;
import com.estoque.application.usecase.ResolverProdutoPorCodigoLidoService;
import com.estoque.application.usecase.RetryingStockExitUseCase;
import com.estoque.application.usecase.TransferStockService;
import com.estoque.application.usecase.UpdateProductService;
import com.estoque.domain.service.InventorySummaryService;
import com.estoque.domain.service.StockTransferService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UseCaseConfiguration {

    @Bean
    InventorySummaryService inventorySummaryService() {
        return new InventorySummaryService();
    }

    @Bean
    StockTransferService stockTransferService() {
        return new StockTransferService();
    }

    @Bean
    RegisterProductUseCase registerProductUseCase(ProductRepository products) {
        return new RegisterProductService(products);
    }

    @Bean
    UpdateProductUseCase updateProductUseCase(ProductRepository products) {
        return new UpdateProductService(products);
    }

    @Bean
    ActivateProductUseCase activateProductUseCase(ProductRepository products) {
        return new ActivateProductService(products);
    }

    @Bean
    DeactivateProductUseCase deactivateProductUseCase(ProductRepository products) {
        return new DeactivateProductService(products);
    }

    @Bean
    RegisterSupplierUseCase registerSupplierUseCase(SupplierRepository suppliers) {
        return new RegisterSupplierService(suppliers);
    }

    @Bean
    RegisterWarehouseUseCase registerWarehouseUseCase(WarehouseRepository warehouses) {
        return new RegisterWarehouseService(warehouses);
    }

    @Bean
    RegisterStockEntryUseCase registerStockEntryUseCase(
            ProductRepository products,
            WarehouseRepository warehouses,
            StockBalanceRepository balances,
            StockMovementRepository movements,
            ClockPort clock,
            TransactionPort transactions) {
        return new RegisterStockEntryService(
                products, warehouses, balances, movements, clock, transactions);
    }

    @Bean
    RegisterStockExitUseCase registerStockExitUseCase(
            ProductRepository products,
            WarehouseRepository warehouses,
            StockBalanceRepository balances,
            StockMovementRepository movements,
            ClockPort clock,
            TransactionPort transactions) {
        RegisterStockExitUseCase service = new RegisterStockExitService(
                products, warehouses, balances, movements, clock, transactions);
        return new RetryingStockExitUseCase(service);
    }

    @Bean
    RegisterInventoryAdjustmentUseCase registerInventoryAdjustmentUseCase(
            ProductRepository products,
            WarehouseRepository warehouses,
            StockBalanceRepository balances,
            StockMovementRepository movements,
            ClockPort clock,
            TransactionPort transactions) {
        return new RegisterInventoryAdjustmentService(
                products, warehouses, balances, movements, clock, transactions);
    }

    @Bean
    TransferStockUseCase transferStockUseCase(
            ProductRepository products,
            WarehouseRepository warehouses,
            StockBalanceRepository balances,
            StockMovementRepository movements,
            ClockPort clock,
            TransactionPort transactions,
            StockTransferService transferService) {
        return new TransferStockService(
                products, warehouses, balances, movements, clock, transactions, transferService);
    }

    @Bean
    GetStockBalanceUseCase getStockBalanceUseCase(
            ProductRepository products,
            WarehouseRepository warehouses,
            StockBalanceRepository balances) {
        return new GetStockBalanceService(products, warehouses, balances);
    }

    @Bean
    ListProductsUseCase listProductsUseCase(ProductRepository products) {
        return new ListProductsService(products);
    }

    @Bean
    ResolverProdutoPorCodigoLidoUseCase resolverProdutoPorCodigoLidoUseCase(
            ProductRepository products,
            StockBalanceRepository balances) {
        return new ResolverProdutoPorCodigoLidoService(products, balances);
    }

    @Bean
    ListSuppliersUseCase listSuppliersUseCase(SupplierRepository suppliers) {
        return new ListSuppliersService(suppliers);
    }

    @Bean
    ListWarehousesUseCase listWarehousesUseCase(WarehouseRepository warehouses) {
        return new ListWarehousesService(warehouses);
    }

    @Bean
    ListStockBalancesUseCase listStockBalancesUseCase(StockBalanceRepository balances) {
        return new ListStockBalancesService(balances);
    }

    @Bean
    GetMovementStatementUseCase getMovementStatementUseCase(
            ProductRepository products,
            WarehouseRepository warehouses,
            StockMovementRepository movements) {
        return new GetMovementStatementService(products, warehouses, movements);
    }

    @Bean
    ListReplenishmentProductsUseCase listReplenishmentProductsUseCase(
            ProductRepository products,
            StockBalanceRepository balances,
            InventorySummaryService summaries) {
        return new ListReplenishmentProductsService(products, balances, summaries);
    }

    @Bean
    GetInventoryValueUseCase getInventoryValueUseCase(
            StockBalanceRepository balances,
            InventorySummaryService summaries) {
        return new GetInventoryValueService(balances, summaries);
    }
}
