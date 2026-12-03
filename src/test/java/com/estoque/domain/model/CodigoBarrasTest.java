package com.estoque.domain.model;

import com.estoque.domain.exception.CodigoBarrasInvalidoException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CodigoBarrasTest {

    @Test
    void deveAceitarEan13Valido() {
        assertEquals("4006381333931", new CodigoBarras("4006381333931").value());
    }

    @Test
    void deveAceitarEan8Valido() {
        assertEquals("96385074", new CodigoBarras("96385074").value());
    }

    @Test
    void deveAceitarUpcAValido() {
        assertEquals("036000291452", new CodigoBarras("036000291452").value());
    }

    @Test
    void deveRejeitarDigitoVerificadorIncorreto() {
        assertThrows(CodigoBarrasInvalidoException.class,
                () -> new CodigoBarras("4006381333932"));
    }

    @Test
    void deveRejeitarTamanhoIncorreto() {
        assertThrows(CodigoBarrasInvalidoException.class, () -> new CodigoBarras("1234567"));
    }

    @Test
    void deveRejeitarLetras() {
        assertThrows(CodigoBarrasInvalidoException.class,
                () -> new CodigoBarras("40063813339A1"));
    }

    @Test
    void deveRejeitarNuloEVazio() {
        assertThrows(CodigoBarrasInvalidoException.class, () -> new CodigoBarras(null));
        assertThrows(CodigoBarrasInvalidoException.class, () -> new CodigoBarras(""));
    }

    @Test
    void deveNormalizarCodigoLidoERemoverControles() {
        CodigoLido code = new CodigoLido("\u0001  SKU-01\t ");

        assertEquals("SKU-01", code.value());
        assertTrue(code.comoCodigoBarras().isEmpty());
        assertEquals(new Sku("SKU-01"), code.comoSku());
    }

    @Test
    void deveAceitarCodigoQrComCaracteresEspeciais() {
        CodigoLido code = new CodigoLido("SKU/01?x=1&y=%2F");

        assertEquals("SKU/01?x=1&y=%2F", code.value());
    }

    @Test
    void deveRejeitarCodigoLidoNuloVazioOuMaiorQue64Caracteres() {
        assertThrows(CodigoBarrasInvalidoException.class, () -> new CodigoLido(null));
        assertThrows(CodigoBarrasInvalidoException.class, () -> new CodigoLido("\u0001\t"));
        assertThrows(CodigoBarrasInvalidoException.class,
                () -> new CodigoLido("X".repeat(65)));
    }
}
