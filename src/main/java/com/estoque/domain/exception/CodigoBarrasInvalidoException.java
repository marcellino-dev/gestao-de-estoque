package com.estoque.domain.exception;

public class CodigoBarrasInvalidoException extends IllegalArgumentException {

    public CodigoBarrasInvalidoException(String message) {
        super(message);
    }
}
