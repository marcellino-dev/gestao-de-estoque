package com.estoque.domain.exception;

public class InvalidMovementException extends DomainRuleViolationException {

    public InvalidMovementException(String message) {
        super(message);
    }
}
