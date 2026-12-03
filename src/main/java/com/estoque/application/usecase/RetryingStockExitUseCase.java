package com.estoque.application.usecase;

import com.estoque.application.port.in.RegisterStockExitUseCase;
import com.estoque.application.port.in.StockBalanceConflictException;
import com.estoque.domain.model.StockMovement;

import java.util.Objects;

public class RetryingStockExitUseCase implements RegisterStockExitUseCase {

    private static final int MAX_ATTEMPTS = 3;
    private final RegisterStockExitUseCase delegate;

    public RetryingStockExitUseCase(RegisterStockExitUseCase delegate) {
        this.delegate = Objects.requireNonNull(delegate);
    }

    @Override
    public StockMovement execute(Command command) {
        StockBalanceConflictException lastConflict = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                return delegate.execute(command);
            } catch (StockBalanceConflictException conflict) {
                lastConflict = conflict;
            }
        }
        throw new StockBalanceConflictException(
                "Saldo permaneceu concorrente após " + MAX_ATTEMPTS + " tentativas; tente novamente",
                lastConflict);
    }
}
