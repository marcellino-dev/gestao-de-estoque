package com.estoque.application.port.in;

import com.estoque.domain.model.Money;

public interface GetInventoryValueUseCase {

    Money execute();
}
