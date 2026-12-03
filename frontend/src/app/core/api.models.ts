export interface Product {
  id: string;
  sku: string;
  codigoBarras: string | null;
  name: string;
  category: string;
  unit: UnitOfMeasure;
  minimumStock: number;
  active: boolean;
}

export type UnitOfMeasure =
  | 'UNIT'
  | 'BOX'
  | 'PACKAGE'
  | 'KILOGRAM'
  | 'GRAM'
  | 'LITER'
  | 'MILLILITER'
  | 'METER'
  | 'CENTIMETER';

export interface Warehouse {
  id: string;
  code: string;
  name: string;
  location: string;
}

export interface Supplier {
  id: string;
  name: string;
  cnpj: string | null;
}

export interface StockBalance {
  sku: string;
  warehouseId: string;
  quantity: number;
  averageUnitCost: number;
}

export interface ProductScanResponse {
  product: Product;
  totalStock: number;
  stockByWarehouse: StockBalance[];
}

export interface ReplenishmentProduct {
  id: string;
  sku: string;
  name: string;
  category: string;
  unit: UnitOfMeasure;
  currentStock: number;
  minimumStock: number;
  shortage: number;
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

export interface TestLoginCredentials {
  admin: { username: string; password: string };
  operator: { username: string; password: string };
}

export interface MovementFilters {
  sku?: string;
  warehouseId?: string;
  type?: MovementType;
  occurredFrom?: string;
  occurredTo?: string;
  oldestFirst?: boolean;
  page: number;
  size: number;
}
