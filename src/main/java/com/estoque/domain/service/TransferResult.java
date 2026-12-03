package com.estoque.domain.service;

import com.estoque.domain.model.StockBalance;
import com.estoque.domain.model.StockMovement;

public record TransferResult(
        StockMovement movement,
        StockBalance sourceBalance,
        StockBalance destinationBalance) {
}
