package com.estoque.domain.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CnpjTest {

    @Test
    void normalizaCnpjValidoComMascara() {
        assertEquals("11222333000181", new Cnpj("11.222.333/0001-81").value());
    }

    @Test
    void rejeitaCnpjComDigitoVerificadorInvalido() {
        assertThrows(IllegalArgumentException.class, () -> new Cnpj("11.222.333/0001-80"));
    }

    @Test
    void rejeitaSequenciaRepetida() {
        assertThrows(IllegalArgumentException.class, () -> new Cnpj("00.000.000/0000-00"));
    }
}
