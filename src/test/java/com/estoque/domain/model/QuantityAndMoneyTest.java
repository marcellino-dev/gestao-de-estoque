package com.estoque.domain.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class QuantityAndMoneyTest {

    @Test
    void deveRejeitarQuantidadeNegativa() {
        assertThrows(IllegalArgumentException.class, () -> Quantity.of("-1"));
    }

    @Test
    void devePermitirQuantidadeFracionadaSomenteEmUnidadeCompativel() {
        Quantity quantity = Quantity.of("1.25");

        quantity.validateFor(UnitOfMeasure.KILOGRAM);
        assertThrows(IllegalArgumentException.class, () -> quantity.validateFor(UnitOfMeasure.UNIT));
    }

    @Test
    void deveArredondarValorMonetarioParaDuasCasasDecimais() {
        assertEquals(new BigDecimal("2.35"), Money.of("2.345").amount());
    }

    @Test
    void deveRejeitarValorMonetarioNegativo() {
        assertThrows(IllegalArgumentException.class, () -> Money.of("-0.01"));
    }
}
