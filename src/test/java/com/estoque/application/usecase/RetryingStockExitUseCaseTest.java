package com.estoque.application.usecase;

import com.estoque.application.port.in.RegisterStockExitUseCase;
import com.estoque.application.port.in.StockBalanceConflictException;
import com.estoque.domain.model.Quantity;
import com.estoque.domain.model.Sku;
import com.estoque.domain.model.StockMovement;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RetryingStockExitUseCaseTest {

    @Mock
    private RegisterStockExitUseCase delegate;

    @Test
    void deveRepetirAteSucessoComNoMaximoTresTentativas() {
        RegisterStockExitUseCase.Command command = command();
        StockMovement movement = StockMovement.exit(
                command.sku(),
                command.warehouseId(),
                command.quantity(),
                Instant.parse("2026-12-03T10:00:00Z"),
                command.responsible(),
                command.reason());
        when(delegate.execute(command))
                .thenThrow(new StockBalanceConflictException(
                        "Conflito", new RuntimeException("Falha de versão")))
                .thenThrow(new StockBalanceConflictException(
                        "Conflito", new RuntimeException("Falha de versão")))
                .thenReturn(movement);

        StockMovement result = new RetryingStockExitUseCase(delegate).execute(command);

        assertEquals(movement, result);
        verify(delegate, times(3)).execute(command);
    }

    @Test
    void deveFalharComConflitoAposEsgotarAsTentativas() {
        RegisterStockExitUseCase.Command command = command();
        when(delegate.execute(command))
                .thenThrow(new StockBalanceConflictException(
                        "Conflito", new RuntimeException("Falha de versão")));

        StockBalanceConflictException exception = assertThrows(
                StockBalanceConflictException.class,
                () -> new RetryingStockExitUseCase(delegate).execute(command));

        assertEquals(
                "Saldo permaneceu concorrente após 3 tentativas; tente novamente",
                exception.getMessage());
        verify(delegate, times(3)).execute(command);
    }

    private RegisterStockExitUseCase.Command command() {
        return new RegisterStockExitUseCase.Command(
                new Sku("CONCURRENT-1"),
                UUID.randomUUID(),
                Quantity.of("1"),
                "operador",
                "Venda");
    }
}
