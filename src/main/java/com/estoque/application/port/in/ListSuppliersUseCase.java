package com.estoque.application.port.in;

import com.estoque.domain.model.Supplier;

import java.util.List;

public interface ListSuppliersUseCase {

    List<Supplier> execute();
}
