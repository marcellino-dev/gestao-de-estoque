package com.estoque.domain.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SkuTest {

    @Test
    void deveNormalizarSkuParaMaiusculasSemEspacosExternos() {
        assertEquals("CAFE-01", new Sku("  cafe-01 ").value());
    }

    @Test
    void deveRejeitarSkuVazio() {
        assertThrows(IllegalArgumentException.class, () -> new Sku("  "));
    }
}
