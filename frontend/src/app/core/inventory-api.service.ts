import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import {
  AdjustmentDirection,
  MovementFilters,
  MovementType,
  PageResponse,
  Product,
  StockMovement,
} from './api.models';

const API_BASE = '/api/v1';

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

@Injectable({ providedIn: 'root' })
export class InventoryApiService {
  constructor(private readonly http: HttpClient) {}

  listProducts() {
    return this.http.get<Product[]>(`${API_BASE}/products`);
  }

  listReplenishmentProducts() {
    return this.http.get<Product[]>(`${API_BASE}/products/replenishment`);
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
    return this.http.get<PageResponse<StockMovement>>(`${API_BASE}/stock-movements`, { params });
  }
}
