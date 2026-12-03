package com.estoque.application.usecase;

import com.estoque.application.port.in.ProdutoNaoEncontradoException;
import com.estoque.application.port.in.ResolverProdutoPorCodigoLidoUseCase;
import com.estoque.application.port.out.ProductRepository;
import com.estoque.application.port.out.StockBalanceRepository;
import com.estoque.domain.model.Product;
import com.estoque.domain.model.CodigoLido;
import com.estoque.domain.model.Quantity;
import com.estoque.domain.model.StockBalance;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class ResolverProdutoPorCodigoLidoService implements ResolverProdutoPorCodigoLidoUseCase {

    private final ProductRepository products;
    private final StockBalanceRepository balances;

    public ResolverProdutoPorCodigoLidoService(
            ProductRepository products,
            StockBalanceRepository balances) {
        this.products = Objects.requireNonNull(products);
        this.balances = Objects.requireNonNull(balances);
    }

    @Override
    public Result execute(Query query) {
        Objects.requireNonNull(query, "Consulta não pode ser nula");
        CodigoLido codigoLido = new CodigoLido(query.codigoLido());

        Optional<Product> product = codigoLido.comoCodigoBarras()
                .flatMap(products::findByCodigoBarras);
        if (product.isEmpty()) {
            product = products.findBySku(codigoLido.comoSku());
        }
        Product resolved = product.orElseThrow(
                () -> new ProdutoNaoEncontradoException(codigoLido.value()));

        List<StockBalance> stockByWarehouse = balances.findAllBySku(resolved.sku());
        Quantity totalStock = stockByWarehouse.stream()
                .map(StockBalance::quantity)
                .reduce(Quantity.zero(), Quantity::add);
        return new Result(resolved, totalStock, stockByWarehouse);
    }
}
