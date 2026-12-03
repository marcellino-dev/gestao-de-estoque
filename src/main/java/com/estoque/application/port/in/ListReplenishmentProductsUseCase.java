package com.estoque.application.port.in;

import com.estoque.domain.model.ReplenishmentItem;

import java.util.List;

public interface ListReplenishmentProductsUseCase {

    List<ReplenishmentItem> execute();
}
