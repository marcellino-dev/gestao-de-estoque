package com.estoque.application.usecase;

import com.estoque.application.port.in.ProdutoNaoEncontradoException;
import com.estoque.application.port.in.ResolverProdutoPorCodigoLidoUseCase;
import com.estoque.application.port.out.ProductRepository;
import com.estoque.application.port.out.StockBalanceRepository;
import com.estoque.domain.exception.CodigoBarrasInvalidoException;
import com.estoque.domain.model.CodigoBarras;
import com.estoque.domain.model.Money;
import com.estoque.domain.model.Product;
import com.estoque.domain.model.Quantity;
import com.estoque.domain.model.Sku;
import com.estoque.domain.model.StockBalance;
import com.estoque.domain.model.UnitOfMeasure;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ResolverProdutoPorCodigoLidoTest {

    private final ProductRepository products = mock(ProductRepository.class);
    private final StockBalanceRepository balances = mock(StockBalanceRepository.class);
    private final ResolverProdutoPorCodigoLidoService service =
            new ResolverProdutoPorCodigoLidoService(products, balances);

    @Test
    void deveResolverPorCodigoBarrasAntesDeTentarSku() {
        Product byBarcode = product("EAN-PRODUCT", null);
        Product bySku = product("4006381333931", null);
        CodigoBarras barcode = new CodigoBarras("4006381333931");
        when(products.findByCodigoBarras(barcode)).thenReturn(Optional.of(byBarcode));
        when(products.findBySku(new Sku(barcode.value()))).thenReturn(Optional.of(bySku));
        when(balances.findAllBySku(byBarcode.sku())).thenReturn(List.of(balance(byBarcode, "3")));

        ResolverProdutoPorCodigoLidoUseCase.Result result = service.execute(
                new ResolverProdutoPorCodigoLidoUseCase.Query(barcode.value()));

        assertEquals(byBarcode, result.product());
        assertEquals(Quantity.of("3"), result.totalStock());
        verify(products, never()).findBySku(new Sku(barcode.value()));
    }

    @Test
    void deveResolverPorSkuQuandoCodigoNaoForCodigoBarras() {
        Product product = product("SKU-01", null);
        when(products.findBySku(product.sku())).thenReturn(Optional.of(product));
        when(balances.findAllBySku(product.sku())).thenReturn(List.of(balance(product, "2")));

        ResolverProdutoPorCodigoLidoUseCase.Result result = service.execute(
                new ResolverProdutoPorCodigoLidoUseCase.Query(" sku-01 "));

        assertEquals(product, result.product());
        verify(products, never()).findByCodigoBarras(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void deveTentarSkuDepoisDeCodigoBarrasValidoNaoEncontrado() {
        String value = "4006381333931";
        Product product = product(value, null);
        when(products.findByCodigoBarras(new CodigoBarras(value))).thenReturn(Optional.empty());
        when(products.findBySku(new Sku(value))).thenReturn(Optional.of(product));
        when(balances.findAllBySku(product.sku())).thenReturn(List.of());

        ResolverProdutoPorCodigoLidoUseCase.Result result = service.execute(
                new ResolverProdutoPorCodigoLidoUseCase.Query(value));

        assertEquals(product, result.product());
        InOrder order = inOrder(products);
        order.verify(products).findByCodigoBarras(new CodigoBarras(value));
        order.verify(products).findBySku(new Sku(value));
    }

    @Test
    void deveRetornarNaoEncontradoQuandoCodigoNaoResolverProduto() {
        when(products.findBySku(new Sku("UNKNOWN"))).thenReturn(Optional.empty());

        assertThrows(ProdutoNaoEncontradoException.class, () -> service.execute(
                new ResolverProdutoPorCodigoLidoUseCase.Query("UNKNOWN")));
        verifyNoInteractions(balances);
    }

    @Test
    void deveRejeitarCodigoLidoInvalidoAntesDeConsultarOsPorts() {
        assertThrows(CodigoBarrasInvalidoException.class, () -> service.execute(
                new ResolverProdutoPorCodigoLidoUseCase.Query("X".repeat(65))));
        verifyNoInteractions(products, balances);
    }

    private Product product(String sku, CodigoBarras barcode) {
        return Product.create(
                new Sku(sku),
                "Produto " + sku,
                "Categoria",
                UnitOfMeasure.UNIT,
                Quantity.zero(),
                barcode);
    }

    private StockBalance balance(Product product, String quantity) {
        return new StockBalance(
                product.sku(),
                UUID.randomUUID(),
                Quantity.of(quantity),
                Money.of("2.00"));
    }
}
