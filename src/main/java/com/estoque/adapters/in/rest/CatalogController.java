package com.estoque.adapters.in.rest;

import com.estoque.adapters.in.rest.dto.ApiDtos.RegisterSupplierRequest;
import com.estoque.adapters.in.rest.dto.ApiDtos.RegisterWarehouseRequest;
import com.estoque.adapters.in.rest.dto.ApiDtos.SupplierResponse;
import com.estoque.adapters.in.rest.dto.ApiDtos.WarehouseResponse;
import com.estoque.adapters.in.rest.mapper.RestMapper;
import com.estoque.application.port.in.RegisterSupplierUseCase;
import com.estoque.application.port.in.RegisterWarehouseUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Cadastros auxiliares")
@SecurityRequirement(name = "bearerAuth")
public class CatalogController {

    private final RegisterSupplierUseCase registerSupplier;
    private final RegisterWarehouseUseCase registerWarehouse;

    public CatalogController(
            RegisterSupplierUseCase registerSupplier,
            RegisterWarehouseUseCase registerWarehouse) {
        this.registerSupplier = registerSupplier;
        this.registerWarehouse = registerWarehouse;
    }

    @PostMapping("/suppliers")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastrar fornecedor")
    public SupplierResponse registerSupplier(@Valid @RequestBody RegisterSupplierRequest request) {
        return RestMapper.toResponse(
                registerSupplier.execute(new RegisterSupplierUseCase.Command(request.name())));
    }

    @PostMapping("/warehouses")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastrar depósito")
    public WarehouseResponse registerWarehouse(@Valid @RequestBody RegisterWarehouseRequest request) {
        return RestMapper.toResponse(registerWarehouse.execute(
                new RegisterWarehouseUseCase.Command(request.name(), request.location())));
    }
}
