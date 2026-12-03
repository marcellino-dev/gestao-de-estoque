package com.estoque.adapters.in.rest;

import com.estoque.adapters.in.rest.dto.ApiDtos.ProductResponse;
import com.estoque.adapters.in.rest.dto.ApiDtos.ProductScanResponse;
import com.estoque.adapters.in.rest.dto.ApiDtos.ReplenishmentResponse;
import com.estoque.adapters.in.rest.dto.ApiDtos.RegisterProductRequest;
import com.estoque.adapters.in.rest.dto.ApiDtos.StockBalanceResponse;
import com.estoque.adapters.in.rest.dto.ApiDtos.UpdateProductRequest;
import com.estoque.adapters.in.rest.mapper.RestMapper;
import com.estoque.application.port.in.ActivateProductUseCase;
import com.estoque.application.port.in.DeactivateProductUseCase;
import com.estoque.application.port.in.ListProductsUseCase;
import com.estoque.application.port.in.ListReplenishmentProductsUseCase;
import com.estoque.application.port.in.RegisterProductUseCase;
import com.estoque.application.port.in.ResolverProdutoPorCodigoLidoUseCase;
import com.estoque.application.port.in.UpdateProductUseCase;
import com.estoque.domain.model.CodigoBarras;
import com.estoque.domain.model.Quantity;
import com.estoque.domain.model.Sku;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/products")
@Tag(name = "Produtos")
@SecurityRequirement(name = "bearerAuth")
public class ProductController {

    private final RegisterProductUseCase registerProduct;
    private final UpdateProductUseCase updateProduct;
    private final ActivateProductUseCase activateProduct;
    private final DeactivateProductUseCase deactivateProduct;
    private final ListProductsUseCase listProducts;
    private final ListReplenishmentProductsUseCase listReplenishmentProducts;
    private final ResolverProdutoPorCodigoLidoUseCase resolverProdutoPorCodigoLido;

    public ProductController(
            RegisterProductUseCase registerProduct,
            UpdateProductUseCase updateProduct,
            ActivateProductUseCase activateProduct,
            DeactivateProductUseCase deactivateProduct,
            ListProductsUseCase listProducts,
            ListReplenishmentProductsUseCase listReplenishmentProducts,
            ResolverProdutoPorCodigoLidoUseCase resolverProdutoPorCodigoLido) {
        this.registerProduct = registerProduct;
        this.updateProduct = updateProduct;
        this.activateProduct = activateProduct;
        this.deactivateProduct = deactivateProduct;
        this.listProducts = listProducts;
        this.listReplenishmentProducts = listReplenishmentProducts;
        this.resolverProdutoPorCodigoLido = resolverProdutoPorCodigoLido;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastrar produto")
    public ProductResponse register(@Valid @RequestBody RegisterProductRequest request) {
        var command = new RegisterProductUseCase.Command(
                new Sku(request.sku()),
                request.name(),
                request.category(),
                request.unit(),
                RestMapper.quantity(request.minimumStock()),
                request.codigoBarras() == null ? null : new CodigoBarras(request.codigoBarras()));
        return RestMapper.toResponse(registerProduct.execute(command));
    }

    @PutMapping("/{productId}")
    @Operation(summary = "Atualizar dados do produto")
    public ProductResponse update(
            @PathVariable UUID productId,
            @Valid @RequestBody UpdateProductRequest request) {
        var command = new UpdateProductUseCase.Command(
                productId,
                request.name(),
                request.category(),
                RestMapper.quantity(request.minimumStock()),
                request.codigoBarras() == null ? null : new CodigoBarras(request.codigoBarras()));
        return RestMapper.toResponse(updateProduct.execute(command));
    }

    @PatchMapping("/{productId}/activation")
    @Operation(summary = "Ativar ou inativar produto")
    public ProductResponse setActivation(
            @PathVariable UUID productId,
            @Valid @RequestBody ActivationRequest request) {
        var command = new ActivateProductUseCase.Command(productId);
        var product = request.active()
                ? activateProduct.execute(command)
                : deactivateProduct.execute(new DeactivateProductUseCase.Command(productId));
        return RestMapper.toResponse(product);
    }

    @GetMapping
    @Operation(summary = "Listar produtos cadastrados")
    public List<ProductResponse> list() {
        return listProducts.execute().stream()
                .map(RestMapper::toResponse)
                .toList();
    }

    @GetMapping("/scan")
    @Operation(
            summary = "Resolver código lido por scanner",
            description = "Busca primeiro um código EAN/UPC cadastrado e depois o SKU exato. "
                    + "O código é query parameter para preservar caracteres especiais de QR Codes.")
    public ProductScanResponse scan(@RequestParam("codigo") String codigo) {
        ResolverProdutoPorCodigoLidoUseCase.Result result = resolverProdutoPorCodigoLido.execute(
                new ResolverProdutoPorCodigoLidoUseCase.Query(codigo));
        List<StockBalanceResponse> stockByWarehouse = result.stockByWarehouse().stream()
                .map(RestMapper::toResponse)
                .toList();
        return new ProductScanResponse(
                RestMapper.toResponse(result.product()),
                result.totalStock().value(),
                stockByWarehouse);
    }

    @GetMapping("/replenishment")
    @Operation(summary = "Listar produtos abaixo do estoque mínimo")
    public List<ReplenishmentResponse> replenishment() {
        return listReplenishmentProducts.execute().stream()
                .map(ReplenishmentResponse::from)
                .toList();
    }

    public record ActivationRequest(@NotNull Boolean active) {
    }
}
