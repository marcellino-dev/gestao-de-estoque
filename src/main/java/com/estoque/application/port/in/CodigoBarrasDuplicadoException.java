package com.estoque.application.port.in;

public class CodigoBarrasDuplicadoException extends ResourceConflictException {

    public CodigoBarrasDuplicadoException(String codigoBarras) {
        super("Código de barras já pertence a outro produto: " + codigoBarras);
    }

    public CodigoBarrasDuplicadoException(String codigoBarras, Throwable cause) {
        super("Código de barras já pertence a outro produto: " + codigoBarras, cause);
    }
}
