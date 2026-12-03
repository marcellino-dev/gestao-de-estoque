package com.estoque.domain.service;

import com.estoque.domain.model.Money;
import com.estoque.domain.model.Product;
import com.estoque.domain.model.Quantity;
import com.estoque.domain.model.ReplenishmentItem;
import com.estoque.domain.model.Sku;
import com.estoque.domain.model.StockBalance;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class InventorySummaryService {

    public List<Product> productsBelowMinimum(
            Collection<Product> products,
            Collection<StockBalance> balances) {
        Map<Sku, Quantity> availableBySku = balances.stream()
                .collect(Collectors.toMap(
                        StockBalance::sku,
                        StockBalance::quantity,
                        Quantity::add));

        return products.stream()
                .filter(Product::active)
                .filter(product -> product.isBelowMinimum(
                        availableBySku.getOrDefault(product.sku(), Quantity.zero())))
                .toList();
    }

    public List<ReplenishmentItem> replenishmentItems(
            Collection<Product> products,
            Collection<StockBalance> balances) {
        Map<Sku, Quantity> availableBySku = balances.stream()
                .collect(Collectors.toMap(
                        StockBalance::sku,
                        StockBalance::quantity,
                        Quantity::add));

        return products.stream()
                .filter(Product::active)
                .filter(product -> product.isBelowMinimum(
                        availableBySku.getOrDefault(product.sku(), Quantity.zero())))
                .map(product -> {
                    Quantity current = availableBySku.getOrDefault(product.sku(), Quantity.zero());
                    Quantity shortage = product.minimumStock().subtract(current);
                    return new ReplenishmentItem(product, current, shortage);
                })
                .filter(item -> item.shortage().isPositive())
                .toList();
    }

    public Money totalInventoryValue(Collection<StockBalance> balances) {
        return balances.stream()
                .map(balance -> balance.averageUnitCost().multiply(balance.quantity()))
                .reduce(Money.zero(), Money::add);
    }
}
