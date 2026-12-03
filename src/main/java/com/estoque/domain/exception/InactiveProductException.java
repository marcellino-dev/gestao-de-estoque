package com.estoque.domain.exception;

public class InactiveProductException extends DomainRuleViolationException {

    public InactiveProductException() {
        super("Produto inativo não pode receber movimentações");
    }
}
