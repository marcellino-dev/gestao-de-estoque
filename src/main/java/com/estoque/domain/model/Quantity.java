package com.estoque.domain.model;

import com.estoque.domain.exception.InsufficientStockException;

import java.math.BigDecimal;
import java.util.Objects;

public record Quantity(BigDecimal value) {

    public Quantity {
        Objects.requireNonNull(value, "Quantidade não pode ser nula");
        if (value.signum() < 0) {
            throw new IllegalArgumentException("Quantidade não pode ser negativa");
        }
        value = value.signum() == 0 ? BigDecimal.ZERO : value.stripTrailingZeros();
    }

    public static Quantity of(String value) {
        return new Quantity(new BigDecimal(value));
    }

    public static Quantity zero() {
        return new Quantity(BigDecimal.ZERO);
    }

    public Quantity add(Quantity other) {
        return new Quantity(value.add(other.value));
    }

    public Quantity subtract(Quantity other) {
        Objects.requireNonNull(other, "Quantidade a subtrair não pode ser nula");
        BigDecimal result = value.subtract(other.value);
        if (result.signum() < 0) {
            throw new InsufficientStockException();
        }
        return new Quantity(result);
    }

    public boolean isPositive() {
        return value.signum() > 0;
    }

    public boolean isLessThan(Quantity other) {
        return value.compareTo(other.value) < 0;
    }

    public void validateFor(UnitOfMeasure unit) {
        Objects.requireNonNull(unit, "Unidade de medida não pode ser nula");
        if (!unit.allowsFractionalQuantity() && value.stripTrailingZeros().scale() > 0) {
            throw new IllegalArgumentException(
                    "Unidade de medida " + unit + " não permite quantidade fracionada");
        }
    }
}
