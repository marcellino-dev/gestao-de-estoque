package com.estoque.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public record Money(BigDecimal amount) {

    private static final int SCALE = 2;
    private static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_UP;

    public Money {
        Objects.requireNonNull(amount, "Valor monetário não pode ser nulo");
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("Valor monetário não pode ser negativo");
        }
        amount = amount.setScale(SCALE, ROUNDING_MODE);
    }

    public static Money of(String amount) {
        return new Money(new BigDecimal(amount));
    }

    public static Money zero() {
        return new Money(BigDecimal.ZERO);
    }

    public Money add(Money other) {
        return new Money(amount.add(other.amount));
    }

    public Money multiply(Quantity quantity) {
        return new Money(amount.multiply(quantity.value()));
    }

    public static Money weightedAverage(
            Money existingCost,
            Quantity existingQuantity,
            Money addedCost,
            Quantity addedQuantity) {
        Quantity totalQuantity = existingQuantity.add(addedQuantity);
        if (!totalQuantity.isPositive()) {
            return zero();
        }

        BigDecimal totalCost = existingCost.amount.multiply(existingQuantity.value())
                .add(addedCost.amount.multiply(addedQuantity.value()));
        BigDecimal average = totalCost.divide(
                totalQuantity.value(), SCALE + 8, ROUNDING_MODE);
        return new Money(average);
    }
}
