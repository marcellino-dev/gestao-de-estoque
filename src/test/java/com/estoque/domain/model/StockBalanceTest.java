package com.estoque.domain.model;

import com.estoque.domain.exception.InactiveProductException;
import com.estoque.domain.exception.InsufficientStockException;
import com.estoque.domain.exception.InvalidMovementException;
import com.estoque.domain.service.StockTransferService;
import com.estoque.domain.service.TransferResult;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StockBalanceTest {

    private static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");
    private static final UUID WAREHOUSE_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID SECOND_WAREHOUSE_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");

    @Test
    void deveAtualizarSaldoECustoMedioPonderadoNasEntradas() {
        Product product = product(UnitOfMeasure.KILOGRAM, "2");
        StockBalance balance = StockBalance.empty(product, WAREHOUSE_ID);

        StockBalance afterFirstEntry = balance.apply(product, entry(product, "10", "2.00"));
        StockBalance afterSecondEntry = afterFirstEntry.apply(product, entry(product, "5", "4.00"));

        assertEquals(0, afterSecondEntry.quantity().value().compareTo(new BigDecimal("15")));
        assertEquals(new BigDecimal("2.67"), afterSecondEntry.averageUnitCost().amount());
    }

    @Test
    void deveImpedirSaidaQueDeixeSaldoNegativoSemAlterarSaldoOriginal() {
        Product product = product(UnitOfMeasure.UNIT, "0");
        StockBalance balance = receive(product, "2", "1.00");

        assertThrows(InsufficientStockException.class, () -> balance.apply(product, exit(product, "3")));
        assertEquals(0, balance.quantity().value().compareTo(new BigDecimal("2")));
    }

    @Test
    void deveImpedirMovimentacaoDeProdutoInativo() {
        Product product = product(UnitOfMeasure.UNIT, "0").deactivate();
        StockBalance balance = StockBalance.empty(product, WAREHOUSE_ID);

        assertThrows(InactiveProductException.class, () -> balance.apply(product, exit(product, "1")));
    }

    @Test
    void deveRejeitarMovimentacaoFracionadaParaUnidadeInteira() {
        Product product = product(UnitOfMeasure.UNIT, "0");
        StockBalance balance = StockBalance.empty(product, WAREHOUSE_ID);

        assertThrows(IllegalArgumentException.class, () -> balance.apply(product, entry(product, "1.5", "2")));
    }

    @Test
    void deveExigirMotivoNoAjusteDeInventario() {
        assertThrows(InvalidMovementException.class, () -> StockMovement.adjustment(
                new Sku("ITEM-1"),
                WAREHOUSE_ID,
                Quantity.of("1"),
                StockMovement.AdjustmentDirection.INCREASE,
                NOW,
                "operador",
                " ",
                Money.of("1.00")));
    }

    @Test
    void deveAplicarAjusteDeEntradaAoCustoMedio() {
        Product product = product(UnitOfMeasure.UNIT, "0");
        StockBalance balance = receive(product, "2", "2.00");
        StockMovement adjustment = StockMovement.adjustment(
                product.sku(),
                WAREHOUSE_ID,
                Quantity.of("2"),
                StockMovement.AdjustmentDirection.INCREASE,
                NOW,
                "operador",
                "Contagem de inventário",
                Money.of("4.00"));

        StockBalance adjusted = balance.apply(product, adjustment);

        assertEquals(0, adjusted.quantity().value().compareTo(new BigDecimal("4")));
        assertEquals(new BigDecimal("3.00"), adjusted.averageUnitCost().amount());
    }

    @Test
    void deveTransferirSaldoEntreDepositosPreservandoCustoMedio() {
        Product product = product(UnitOfMeasure.UNIT, "0");
        StockBalance source = receive(product, "8", "3.50");
        StockBalance destination = StockBalance.empty(product, SECOND_WAREHOUSE_ID);

        TransferResult result = new StockTransferService().transfer(
                product,
                source,
                destination,
                Quantity.of("3"),
                NOW,
                "operador",
                "Reposição de depósito");

        assertEquals(StockMovement.Type.TRANSFER, result.movement().type());
        assertEquals(0, result.sourceBalance().quantity().value().compareTo(new BigDecimal("5")));
        assertEquals(0, result.destinationBalance().quantity().value().compareTo(new BigDecimal("3")));
        assertEquals(new BigDecimal("3.50"), result.destinationBalance().averageUnitCost().amount());
        assertEquals(0, source.quantity().value().compareTo(new BigDecimal("8")));
        assertEquals(0, destination.quantity().value().compareTo(BigDecimal.ZERO));
    }

    @Test
    void deveManterAmbosOsSaldosOriginaisQuandoTransferenciaFalhar() {
        Product product = product(UnitOfMeasure.UNIT, "0");
        StockBalance source = receive(product, "1", "3.50");
        StockBalance destination = StockBalance.empty(product, SECOND_WAREHOUSE_ID);

        assertThrows(InsufficientStockException.class, () -> new StockTransferService().transfer(
                product,
                source,
                destination,
                Quantity.of("2"),
                NOW,
                "operador",
                "Transferência"));

        assertEquals(0, source.quantity().value().compareTo(BigDecimal.ONE));
        assertEquals(0, destination.quantity().value().compareTo(BigDecimal.ZERO));
    }

    private StockBalance receive(Product product, String quantity, String unitCost) {
        return StockBalance.empty(product, WAREHOUSE_ID)
                .apply(product, entry(product, quantity, unitCost));
    }

    private StockMovement entry(Product product, String quantity, String unitCost) {
        return StockMovement.entry(
                product.sku(),
                WAREHOUSE_ID,
                Quantity.of(quantity),
                NOW,
                "operador",
                "Recebimento",
                Money.of(unitCost));
    }

    private StockMovement exit(Product product, String quantity) {
        return StockMovement.exit(
                product.sku(),
                WAREHOUSE_ID,
                Quantity.of(quantity),
                NOW,
                "operador",
                "Venda");
    }

    private Product product(UnitOfMeasure unit, String minimumStock) {
        return Product.create(
                new Sku("ITEM-1"),
                "Item",
                "Categoria",
                unit,
                Quantity.of(minimumStock));
    }
}
