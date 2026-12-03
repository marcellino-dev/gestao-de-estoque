export interface Product {
  id: string;
  sku: string;
  name: string;
  category: string;
  unit: string;
  minimumStock: number;
  active: boolean;
}

export type MovementType = 'ENTRY' | 'EXIT' | 'ADJUSTMENT' | 'TRANSFER';
export type AdjustmentDirection = 'INCREASE' | 'DECREASE';

export interface StockMovement {
  id: string;
  type: MovementType;
  sku: string;
  sourceWarehouseId: string;
  destinationWarehouseId: string | null;
  quantity: number;
  occurredAt: string;
  responsible: string;
  reason: string;
  unitCost: number | null;
  adjustmentDirection: AdjustmentDirection | null;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface LoginResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
}

export interface MovementFilters {
  sku?: string;
  warehouseId?: string;
  type?: MovementType;
  occurredFrom?: string;
  occurredTo?: string;
  page: number;
  size: number;
}
