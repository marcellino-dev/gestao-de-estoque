package com.estoque.domain.exception;

public class InsufficientStockException extends DomainRuleViolationException {

    public InsufficientStockException() {
        super("A movimentação não pode deixar o saldo negativo");
    }
}
