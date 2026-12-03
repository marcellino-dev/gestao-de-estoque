package com.estoque.domain.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductTest {

    @Test
    void deveCriarProdutoAtivoComDadosNormalizados() {
        Product product = Product.create(
                new Sku(" cafe-01 "),
                "  Café  ",
                "  Mercearia ",
                UnitOfMeasure.UNIT,
                Quantity.of("5"));

        assertEquals("CAFE-01", product.sku().value());
        assertEquals("Café", product.name());
        assertEquals("Mercearia", product.category());
        assertTrue(product.active());
    }

    @Test
    void deveDesativarProdutoSemAlterarAInstanciaOriginal() {
        Product product = product();

        Product inactive = product.deactivate();

        assertTrue(product.active());
        assertFalse(inactive.active());
        assertEquals(product.id(), inactive.id());
    }

    @Test
    void deveRejeitarEstoqueMinimoFracionadoParaUnidadeInteira() {
        assertThrows(IllegalArgumentException.class, () -> Product.create(
                new Sku("ITEM-1"),
                "Item",
                "Categoria",
                UnitOfMeasure.BOX,
                Quantity.of("1.5")));
    }

    @Test
    void deveDefinirERemoverCodigoDeBarrasSemAlterarProdutoOriginal() {
        Product product = product();
        CodigoBarras barcode = new CodigoBarras("4006381333931");

        Product withBarcode = product.definirCodigoBarras(barcode);
        Product withoutBarcode = withBarcode.removerCodigoBarras();

        assertNull(product.codigoBarras());
        assertEquals(barcode, withBarcode.codigoBarras());
        assertNull(withoutBarcode.codigoBarras());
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
