package com.estoque.application.port.out;

public record PageRequest(int page, int size) {

    public PageRequest {
        if (page < 0) {
            throw new IllegalArgumentException("Página deve ser zero ou maior");
        }
        if (size < 1) {
            throw new IllegalArgumentException("Tamanho da página deve ser maior que zero");
        }
    }
}
