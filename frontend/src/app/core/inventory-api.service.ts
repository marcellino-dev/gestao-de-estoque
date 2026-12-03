import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import {
  AdjustmentDirection,
  MovementFilters,
  MovementType,
  PageResponse,
  Product,
  ProductScanResponse,
  ReplenishmentProduct,
  StockBalance,
  StockMovement,
  Supplier,
  TestLoginCredentials,
  UnitOfMeasure,
  Warehouse,
} from './api.models';
import { API_BASE } from './api-base';

export interface EntryRequest {
  sku: string;
  warehouseId: string;
  quantity: number;
  unitCost: number;
  responsible: string;
  reason: string;
}

export interface ExitRequest {
  sku: string;
  warehouseId: string;
  quantity: number;
  responsible: string;
  reason: string;
}

export interface AdjustmentRequest extends ExitRequest {
  direction: AdjustmentDirection;
  unitCost?: number;
}

export interface TransferRequest {
  sku: string;
  sourceWarehouseId: string;
  destinationWarehouseId: string;
  quantity: number;
  responsible: string;
  reason: string;
}

export interface RegisterProductRequest {
  sku: string;
  codigoBarras: string | null;
  name: string;
  category: string;
  unit: UnitOfMeasure;
  minimumStock: number;
}

export interface UpdateProductRequest {
  codigoBarras: string | null;
  name: string;
  category: string;
  minimumStock: number;
}

export interface RegisterWarehouseRequest {
  code: string;
  name: string;
  location: string;
}

export interface RegisterSupplierRequest {
  name: string;
  cnpj: string;
}

@Injectable({ providedIn: 'root' })
export class InventoryApiService {
  constructor(private readonly http: HttpClient) {}

  listProducts() {
    return this.http.get<Product[]>(`${API_BASE}/products`);
  }

  resolveScannedCode(code: string) {
    return this.http.get<ProductScanResponse>(`${API_BASE}/products/scan`, {
      params: { codigo: code },
    });
  }

  testLoginCredentials() {
    return this.http.get<TestLoginCredentials>(`${API_BASE}/auth/test-credentials`);
  }

  listReplenishmentProducts() {
    return this.http.get<ReplenishmentProduct[]>(`${API_BASE}/products/replenishment`);
  }

  listWarehouses() {
    return this.http.get<Warehouse[]>(`${API_BASE}/warehouses`);
  }

  listSuppliers() {
    return this.http.get<Supplier[]>(`${API_BASE}/suppliers`);
  }

  listStockBalances() {
    return this.http.get<StockBalance[]>(`${API_BASE}/stock-balances/all`);
  }

  registerProduct(request: RegisterProductRequest) {
    return this.http.post<Product>(`${API_BASE}/products`, request);
  }

  updateProduct(id: string, request: UpdateProductRequest) {
    return this.http.put<Product>(`${API_BASE}/products/${id}`, request);
  }

  setProductActive(id: string, active: boolean) {
    return this.http.patch<Product>(`${API_BASE}/products/${id}/activation`, { active });
  }

  registerWarehouse(request: RegisterWarehouseRequest) {
    return this.http.post<Warehouse>(`${API_BASE}/warehouses`, request);
  }

  registerSupplier(request: RegisterSupplierRequest) {
    return this.http.post<Supplier>(`${API_BASE}/suppliers`, request);
  }

  registerEntry(request: EntryRequest) {
    return this.http.post<StockMovement>(`${API_BASE}/stock-movements/entries`, request);
  }

  registerExit(request: ExitRequest) {
    return this.http.post<StockMovement>(`${API_BASE}/stock-movements/exits`, request);
  }

  registerAdjustment(request: AdjustmentRequest) {
    return this.http.post<StockMovement>(`${API_BASE}/stock-movements/adjustments`, request);
  }

  transfer(request: TransferRequest) {
    return this.http.post<StockMovement>(`${API_BASE}/stock-movements/transfers`, request);
  }

  statement(filters: MovementFilters) {
    let params = new HttpParams()
      .set('page', filters.page)
      .set('size', filters.size);
    if (filters.sku) params = params.set('sku', filters.sku);
    if (filters.warehouseId) params = params.set('warehouseId', filters.warehouseId);
    if (filters.type) params = params.set('type', filters.type);
    if (filters.occurredFrom) params = params.set('occurredFrom', filters.occurredFrom);
    if (filters.occurredTo) params = params.set('occurredTo', filters.occurredTo);
    if (filters.oldestFirst) params = params.set('oldestFirst', true);
    return this.http.get<PageResponse<StockMovement>>(`${API_BASE}/stock-movements`, { params });
  }
}
