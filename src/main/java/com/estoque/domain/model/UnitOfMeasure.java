package com.estoque.domain.model;

public enum UnitOfMeasure {
    UNIT(false),
    BOX(false),
    PACKAGE(false),
    KILOGRAM(true),
    GRAM(true),
    LITER(true),
    MILLILITER(true),
    METER(true),
    CENTIMETER(true);

    private final boolean allowsFractionalQuantity;

    UnitOfMeasure(boolean allowsFractionalQuantity) {
        this.allowsFractionalQuantity = allowsFractionalQuantity;
    }

    public boolean allowsFractionalQuantity() {
        return allowsFractionalQuantity;
    }
}
