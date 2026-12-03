package com.estoque.adapters.in.rest;

import com.estoque.adapters.in.rest.dto.ApiDtos.AdjustmentRequest;
import com.estoque.adapters.in.rest.dto.ApiDtos.EntryRequest;
import com.estoque.adapters.in.rest.dto.ApiDtos.ExitRequest;
import com.estoque.adapters.in.rest.dto.ApiDtos.InventoryValueResponse;
import com.estoque.adapters.in.rest.dto.ApiDtos.PageResponse;
import com.estoque.adapters.in.rest.dto.ApiDtos.StockBalanceResponse;
import com.estoque.adapters.in.rest.dto.ApiDtos.StockMovementResponse;
import com.estoque.adapters.in.rest.dto.ApiDtos.TransferRequest;
import com.estoque.adapters.in.rest.mapper.RestMapper;
import com.estoque.application.port.in.GetInventoryValueUseCase;
import com.estoque.application.port.in.ListStockBalancesUseCase;
import com.estoque.application.port.in.GetMovementStatementUseCase;
import com.estoque.application.port.in.GetStockBalanceUseCase;
import com.estoque.application.port.in.RegisterInventoryAdjustmentUseCase;
import com.estoque.application.port.in.RegisterStockEntryUseCase;
import com.estoque.application.port.in.RegisterStockExitUseCase;
import com.estoque.application.port.in.TransferStockUseCase;
import com.estoque.application.port.out.PageRequest;
import com.estoque.application.port.out.PageResult;
import com.estoque.domain.model.Money;
import com.estoque.domain.model.Sku;
import com.estoque.domain.model.StockMovement;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Estoque e movimentações")
@SecurityRequirement(name = "bearerAuth")
public class StockController {

    private final RegisterStockEntryUseCase registerEntry;
    private final RegisterStockExitUseCase registerExit;
    private final RegisterInventoryAdjustmentUseCase registerAdjustment;
    private final TransferStockUseCase transferStock;
    private final GetStockBalanceUseCase getStockBalance;
    private final GetMovementStatementUseCase getMovementStatement;
    private final GetInventoryValueUseCase getInventoryValue;
    private final ListStockBalancesUseCase listStockBalances;

    public StockController(
            RegisterStockEntryUseCase registerEntry,
            RegisterStockExitUseCase registerExit,
            RegisterInventoryAdjustmentUseCase registerAdjustment,
            TransferStockUseCase transferStock,
            GetStockBalanceUseCase getStockBalance,
            GetMovementStatementUseCase getMovementStatement,
            GetInventoryValueUseCase getInventoryValue,
            ListStockBalancesUseCase listStockBalances) {
        this.registerEntry = registerEntry;
        this.registerExit = registerExit;
        this.registerAdjustment = registerAdjustment;
        this.transferStock = transferStock;
        this.getStockBalance = getStockBalance;
        this.getMovementStatement = getMovementStatement;
        this.getInventoryValue = getInventoryValue;
        this.listStockBalances = listStockBalances;
    }

    @PostMapping("/stock-movements/entries")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar entrada de estoque")
    public StockMovementResponse registerEntry(@Valid @RequestBody EntryRequest request) {
        var command = new RegisterStockEntryUseCase.Command(
                new Sku(request.sku()),
                request.warehouseId(),
                RestMapper.quantity(request.quantity()),
                RestMapper.money(request.unitCost()),
                request.responsible(),
                request.reason());
        return RestMapper.toResponse(registerEntry.execute(command));
    }

    @PostMapping("/stock-movements/exits")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar saída de estoque")
    public StockMovementResponse registerExit(@Valid @RequestBody ExitRequest request) {
        var command = new RegisterStockExitUseCase.Command(
                new Sku(request.sku()),
                request.warehouseId(),
                RestMapper.quantity(request.quantity()),
                request.responsible(),
                request.reason());
        return RestMapper.toResponse(registerExit.execute(command));
    }

    @PostMapping("/stock-movements/adjustments")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar ajuste de inventário")
    public StockMovementResponse registerAdjustment(@Valid @RequestBody AdjustmentRequest request) {
        var command = new RegisterInventoryAdjustmentUseCase.Command(
                new Sku(request.sku()),
                request.warehouseId(),
                RestMapper.quantity(request.quantity()),
                request.direction(),
                request.responsible(),
                request.reason());
        return RestMapper.toResponse(registerAdjustment.execute(command));
    }

    @PostMapping("/stock-movements/transfers")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Transferir estoque entre depósitos")
    public StockMovementResponse transfer(@Valid @RequestBody TransferRequest request) {
        var command = new TransferStockUseCase.Command(
                new Sku(request.sku()),
                request.sourceWarehouseId(),
                request.destinationWarehouseId(),
                RestMapper.quantity(request.quantity()),
                request.responsible(),
                request.reason());
        return RestMapper.toResponse(transferStock.execute(command));
    }

    @GetMapping("/stock-balances")
    @Operation(summary = "Consultar saldo por produto e depósito")
    public StockBalanceResponse balance(
            @RequestParam String sku,
            @RequestParam UUID warehouseId) {
        return RestMapper.toResponse(
                getStockBalance.execute(new GetStockBalanceUseCase.Query(sku, warehouseId)));
    }

    @GetMapping("/stock-balances/all")
    @Operation(summary = "Listar saldos para todos os produtos e depósitos")
    public List<StockBalanceResponse> balances() {
        return listStockBalances.execute().stream()
                .map(RestMapper::toResponse)
                .toList();
    }

    @GetMapping("/stock-movements")
    @Operation(summary = "Consultar extrato de movimentações")
    public PageResponse<StockMovementResponse> statement(
            @RequestParam(required = false) String sku,
            @RequestParam(required = false) UUID warehouseId,
            @RequestParam(required = false) StockMovement.Type type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                    Instant occurredFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                    Instant occurredTo,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "false") boolean oldestFirst) {
        if (sku != null && sku.isBlank()) {
            throw new IllegalArgumentException("SKU não pode ser vazio");
        }
        if (occurredFrom != null && occurredTo != null && occurredFrom.isAfter(occurredTo)) {
            throw new IllegalArgumentException("Data inicial deve ser anterior à data final");
        }
        var query = new GetMovementStatementUseCase.Query(
                sku == null ? null : new Sku(sku),
                warehouseId,
                type,
                occurredFrom,
                occurredTo,
                new PageRequest(page, size),
                oldestFirst);
        PageResult<StockMovement> result = getMovementStatement.execute(query);
        return RestMapper.toResponse(result);
    }

    @GetMapping("/inventory/value")
    @Operation(summary = "Consultar valor total do estoque")
    public InventoryValueResponse inventoryValue() {
        return new InventoryValueResponse(getInventoryValue.execute().amount());
    }
}
