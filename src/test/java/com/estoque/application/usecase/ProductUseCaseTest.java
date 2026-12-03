package com.estoque.application.usecase;

import com.estoque.application.port.in.RegisterProductUseCase;
import com.estoque.application.port.in.CodigoBarrasDuplicadoException;
import com.estoque.application.port.in.ResourceConflictException;
import com.estoque.application.port.in.ResourceNotFoundException;
import com.estoque.application.port.in.UpdateProductUseCase;
import com.estoque.application.port.out.ProductRepository;
import com.estoque.application.port.out.SupplierRepository;
import com.estoque.application.port.out.WarehouseRepository;
import com.estoque.domain.model.Product;
import com.estoque.domain.model.CodigoBarras;
import com.estoque.domain.model.Cnpj;
import com.estoque.domain.model.Quantity;
import com.estoque.domain.model.Sku;
import com.estoque.domain.model.Supplier;
import com.estoque.domain.model.UnitOfMeasure;
import com.estoque.domain.model.Warehouse;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProductUseCaseTest {

    private final ProductRepository productRepository = mock(ProductRepository.class);

    @Test
    void deveCadastrarProdutoQuandoSkuAindaNaoExiste() {
        RegisterProductService service = new RegisterProductService(productRepository);
        RegisterProductUseCase.Command command = productCommand();
        when(productRepository.findBySku(command.sku())).thenReturn(Optional.empty());
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Product saved = service.execute(command);

        assertEquals(command.sku(), saved.sku());
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void deveRejeitarCadastroQuandoSkuJaExiste() {
        RegisterProductService service = new RegisterProductService(productRepository);
        RegisterProductUseCase.Command command = productCommand();
        when(productRepository.findBySku(command.sku())).thenReturn(Optional.of(product()));

        assertThrows(ResourceConflictException.class, () -> service.execute(command));
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void deveRejeitarCodigoDeBarrasQueJaPertenceAOutroProduto() {
        RegisterProductService service = new RegisterProductService(productRepository);
        CodigoBarras barcode = new CodigoBarras("4006381333931");
        RegisterProductUseCase.Command command = new RegisterProductUseCase.Command(
                new Sku("ITEM-2"),
                "Outro item",
                "Categoria",
                UnitOfMeasure.UNIT,
                Quantity.of("2"),
                barcode);
        when(productRepository.findBySku(command.sku())).thenReturn(Optional.empty());
        when(productRepository.findByCodigoBarras(barcode))
                .thenReturn(Optional.of(product().definirCodigoBarras(barcode)));

        assertThrows(CodigoBarrasDuplicadoException.class, () -> service.execute(command));
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void deveRetornarErroAoAtualizarProdutoInexistente() {
        UpdateProductService service = new UpdateProductService(productRepository);
        UUID id = UUID.randomUUID();
        when(productRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.execute(
                new UpdateProductUseCase.Command(
                        id,
                        "Produto novo",
                        "Categoria",
                        Quantity.of("0"))));
    }

    @Test
    void deveAtualizarDadosSemAlterarSkuNemUnidadeDoProduto() {
        Product current = product();
        UpdateProductService service = new UpdateProductService(productRepository);
        when(productRepository.findById(current.id())).thenReturn(Optional.of(current));
        when(productRepository.save(any(Product.class))).thenAnswer(i -> i.getArgument(0));

        Product updated = service.execute(new UpdateProductUseCase.Command(
                current.id(), "Novo nome", "Nova categoria", Quantity.of("4")));

        assertEquals(current.sku(), updated.sku());
        assertEquals(current.unit(), updated.unit());
        assertEquals("Novo nome", updated.name());
    }

    @Test
    void devePermitirManterCodigoDeBarrasDoMesmoProdutoNaEdicao() {
        CodigoBarras barcode = new CodigoBarras("4006381333931");
        Product current = product().definirCodigoBarras(barcode);
        UpdateProductService service = new UpdateProductService(productRepository);
        when(productRepository.findById(current.id())).thenReturn(Optional.of(current));
        when(productRepository.findByCodigoBarras(barcode)).thenReturn(Optional.of(current));
        when(productRepository.save(any(Product.class))).thenAnswer(i -> i.getArgument(0));

        Product updated = service.execute(new UpdateProductUseCase.Command(
                current.id(),
                "Nome atualizado",
                current.category(),
                current.minimumStock(),
                barcode));

        assertEquals(barcode, updated.codigoBarras());
    }

    @Test
    void deveCadastrarFornecedorEDepositoPelosRespectivosPorts() {
        SupplierRepository supplierRepository = mock(SupplierRepository.class);
        WarehouseRepository warehouseRepository = mock(WarehouseRepository.class);
        when(supplierRepository.save(any(Supplier.class))).thenAnswer(i -> i.getArgument(0));
        when(warehouseRepository.save(any(Warehouse.class))).thenAnswer(i -> i.getArgument(0));

        Supplier supplier = new RegisterSupplierService(supplierRepository)
                .execute(new com.estoque.application.port.in.RegisterSupplierUseCase.Command(
                        "Fornecedor A", new Cnpj("11.222.333/0001-81")));
        Warehouse warehouse = new RegisterWarehouseService(warehouseRepository)
                .execute(new com.estoque.application.port.in.RegisterWarehouseUseCase.Command(
                        "WH-A", "Depósito A", "Loja"));

        assertEquals("Fornecedor A", supplier.name());
        assertEquals(new Cnpj("11222333000181"), supplier.cnpj());
        assertEquals("WH-A", warehouse.code());
        assertEquals("Depósito A", warehouse.name());
        verify(supplierRepository).save(any(Supplier.class));
        verify(warehouseRepository).save(any(Warehouse.class));
    }

    private RegisterProductUseCase.Command productCommand() {
        return new RegisterProductUseCase.Command(
                new Sku("ITEM-1"),
                "Item",
                "Categoria",
                UnitOfMeasure.UNIT,
                Quantity.of("2"));
    }

    private Product product() {
        return Product.create(
                new Sku("ITEM-1"),
                "Item",
                "Categoria",
                UnitOfMeasure.UNIT,
                Quantity.of("2"));
    }
}
