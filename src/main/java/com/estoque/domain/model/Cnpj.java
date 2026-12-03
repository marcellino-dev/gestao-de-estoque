package com.estoque.domain.model;

import java.util.Objects;

public record Cnpj(String value) {

    public Cnpj {
        Objects.requireNonNull(value, "CNPJ não pode ser nulo");
        String normalized = value.replaceAll("[./-]", "");
        if (!normalized.matches("\\d{14}") || hasRepeatedDigits(normalized) || !hasValidCheckDigits(normalized)) {
            throw new IllegalArgumentException("CNPJ inválido");
        }
        value = normalized;
    }

    private static boolean hasRepeatedDigits(String value) {
        return value.chars().distinct().count() == 1;
    }

    private static boolean hasValidCheckDigits(String value) {
        int first = calculateDigit(value.substring(0, 12), new int[]{5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2});
        int second = calculateDigit(value.substring(0, 12) + first, new int[]{6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2});
        return value.charAt(12) - '0' == first && value.charAt(13) - '0' == second;
    }

    private static int calculateDigit(String value, int[] weights) {
        int sum = 0;
        for (int index = 0; index < weights.length; index++) {
            sum += (value.charAt(index) - '0') * weights[index];
        }
        int remainder = sum % 11;
        return remainder < 2 ? 0 : 11 - remainder;
    }
}
