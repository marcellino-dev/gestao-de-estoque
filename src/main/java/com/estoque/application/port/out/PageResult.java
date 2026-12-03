package com.estoque.application.port.out;

import java.util.List;

public record PageResult<T>(List<T> content, int page, int size, long totalElements) {

    public PageResult {
        content = List.copyOf(content);
        if (page < 0 || size < 1 || totalElements < 0) {
            throw new IllegalArgumentException("Metadados de paginação inválidos");
        }
    }

    public long totalPages() {
        return totalElements == 0 ? 0 : 1 + (totalElements - 1) / size;
    }
}
