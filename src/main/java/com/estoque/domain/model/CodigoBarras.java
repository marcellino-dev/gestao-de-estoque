package com.estoque.domain.model;

import com.estoque.domain.exception.CodigoBarrasInvalidoException;

public record CodigoBarras(String value) {

    public CodigoBarras {
        if (value == null) {
            throw new CodigoBarrasInvalidoException("Código de barras não pode ser nulo");
        }
        if (!value.matches("[0-9]{8}|[0-9]{12}|[0-9]{13}")) {
            throw new CodigoBarrasInvalidoException(
                    "Código de barras deve conter 8, 12 ou 13 dígitos");
        }
        if (!hasValidCheckDigit(value)) {
            throw new CodigoBarrasInvalidoException(
                    "Dígito verificador do código de barras é inválido");
        }
    }

    private static boolean hasValidCheckDigit(String value) {
        int weightedSum = 0;
        int checkDigitIndex = value.length() - 1;
        for (int index = 0; index < checkDigitIndex; index++) {
            int digit = value.charAt(index) - '0';
            int distanceFromCheckDigit = checkDigitIndex - index;
            weightedSum += digit * (distanceFromCheckDigit % 2 == 1 ? 3 : 1);
        }
        int expectedCheckDigit = (10 - weightedSum % 10) % 10;
        return expectedCheckDigit == value.charAt(checkDigitIndex) - '0';
    }
}
