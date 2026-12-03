package com.estoque.domain.model;

import com.estoque.domain.exception.CodigoBarrasInvalidoException;

import java.util.Optional;

public record CodigoLido(String value) {

    public CodigoLido {
        if (value == null) {
            throw new CodigoBarrasInvalidoException("Código lido não pode ser nulo");
        }
        StringBuilder normalized = new StringBuilder();
        value.codePoints()
                .filter(codePoint -> !Character.isISOControl(codePoint))
                .forEach(normalized::appendCodePoint);
        value = normalized.toString().strip();
        if (value.isEmpty()) {
            throw new CodigoBarrasInvalidoException("Código lido não pode ser vazio");
        }
        if (value.length() > 64) {
            throw new CodigoBarrasInvalidoException("Código lido não pode exceder 64 caracteres");
        }
    }

    public Optional<CodigoBarras> comoCodigoBarras() {
        try {
            return Optional.of(new CodigoBarras(value));
        } catch (CodigoBarrasInvalidoException exception) {
            return Optional.empty();
        }
    }

    public Sku comoSku() {
        return new Sku(value);
    }
}
