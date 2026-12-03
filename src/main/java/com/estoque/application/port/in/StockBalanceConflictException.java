package com.estoque.application.port.in;

public class StockBalanceConflictException extends ResourceConflictException {

    public StockBalanceConflictException(String message, Throwable cause) {
        super(message, cause);
    }
}
