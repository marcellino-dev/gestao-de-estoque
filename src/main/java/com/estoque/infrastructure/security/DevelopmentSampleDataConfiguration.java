package com.estoque.infrastructure.security;

import com.estoque.application.port.in.RegisterProductUseCase;
import com.estoque.application.port.in.RegisterStockEntryUseCase;
import com.estoque.application.port.in.UpdateProductUseCase;
import com.estoque.application.port.out.ProductRepository;
import com.estoque.application.port.out.SupplierRepository;
import com.estoque.application.port.out.WarehouseRepository;
import com.estoque.domain.model.Cnpj;
import com.estoque.domain.model.CodigoBarras;
import com.estoque.domain.model.Money;
import com.estoque.domain.model.Product;
import com.estoque.domain.model.Quantity;
import com.estoque.domain.model.Sku;
import com.estoque.domain.model.Supplier;
import com.estoque.domain.model.UnitOfMeasure;
import com.estoque.domain.model.Warehouse;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.util.List;

@Configuration
@Profile("dev")
public class DevelopmentSampleDataConfiguration {

    @Bean
    ApplicationRunner seedDevelopmentCatalog(
            ProductRepository products,
            SupplierRepository suppliers,
            WarehouseRepository warehouses,
            RegisterProductUseCase registerProduct,
            UpdateProductUseCase updateProduct,
            RegisterStockEntryUseCase registerEntry) {
        return arguments -> {
            Warehouse warehouse = warehouses.findAll().stream()
                    .filter(candidate -> candidate.code().equals("DEMO-01"))
                    .findFirst()
                    .orElseGet(() -> warehouses.save(
                            Warehouse.create("DEMO-01", "Depósito principal", "Loja")));

            List<Supplier> sampleSuppliers = List.of(
                    Supplier.create("Distribuidora Aurora", new Cnpj("11222333000181")),
                    Supplier.create("Atacado Horizonte", new Cnpj("12345678000195")),
                    Supplier.create("Comercial Vale", new Cnpj("98765432000198")));
            for (Supplier supplier : sampleSuppliers) {
                if (suppliers.findAll().stream().noneMatch(
                        existing -> supplier.cnpj().equals(existing.cnpj()))) {
                    suppliers.save(supplier);
                }
            }

            List<SampleProduct> sampleProducts = List.of(
                    new SampleProduct("CAF-001", "Café torrado 500 g", "Mercearia", UnitOfMeasure.PACKAGE, "5", "3", "4006381333931"),
                    new SampleProduct("ARR-001", "Arroz tipo 1 5 kg", "Mercearia", UnitOfMeasure.PACKAGE, "5", "8", "5901234123457"),
                    new SampleProduct("FEI-001", "Feijão carioca 1 kg", "Mercearia", UnitOfMeasure.PACKAGE, "5", "8", "9780201379624"),
                    new SampleProduct("LEI-001", "Leite integral", "Laticínios", UnitOfMeasure.LITER, "8", "8", null),
                    new SampleProduct("MAC-001", "Macarrão espaguete", "Mercearia", UnitOfMeasure.PACKAGE, "5", "8", null),
                    new SampleProduct("AUC-001", "Açúcar refinado 1 kg", "Mercearia", UnitOfMeasure.PACKAGE, "5", "8", null),
                    new SampleProduct("OLE-001", "Óleo de soja 900 ml", "Mercearia", UnitOfMeasure.MILLILITER, "5000", "8000", null),
                    new SampleProduct("FAR-001", "Farinha de trigo 1 kg", "Mercearia", UnitOfMeasure.PACKAGE, "5", "8", null),
                    new SampleProduct("SAL-001", "Sal refinado 1 kg", "Mercearia", UnitOfMeasure.PACKAGE, "5", "8", null),
                    new SampleProduct("QUE-001", "Queijo muçarela", "Laticínios", UnitOfMeasure.KILOGRAM, "3", "8", null));

            for (SampleProduct sample : sampleProducts) {
                Sku sku = new Sku(sample.sku());
                var existing = products.findBySku(sku);
                if (existing.isPresent()) {
                    if (sample.codigoBarras() != null && existing.get().codigoBarras() == null) {
                        Product product = existing.get();
                        updateProduct.execute(new UpdateProductUseCase.Command(
                                product.id(),
                                product.name(),
                                product.category(),
                                product.minimumStock(),
                                new CodigoBarras(sample.codigoBarras())));
                    }
                    continue;
                }
                Product product = registerProduct.execute(new RegisterProductUseCase.Command(
                        sku,
                        sample.name(),
                        sample.category(),
                        sample.unit(),
                        Quantity.of(sample.minimumStock()),
                        sample.codigoBarras() == null ? null : new CodigoBarras(sample.codigoBarras())));
                registerEntry.execute(new RegisterStockEntryUseCase.Command(
                        product.sku(),
                        warehouse.id(),
                        Quantity.of(sample.initialStock()),
                        Money.of("2.50"),
                        "seed-dev",
                        "Estoque inicial de demonstração"));
            }
        };
    }

    private record SampleProduct(
            String sku,
            String name,
            String category,
            UnitOfMeasure unit,
            String minimumStock,
            String initialStock,
            String codigoBarras) {
    }
}
