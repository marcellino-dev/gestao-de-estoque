import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { Product, Warehouse } from '../core/api.models';
import { InventoryApiService } from '../core/inventory-api.service';
import { MovementPage } from './movement.page';

describe('MovementPage conditional fields', () => {
  let api: jasmine.SpyObj<InventoryApiService>;
  let auth: jasmine.SpyObj<AuthService>;

  beforeEach(async () => {
    api = jasmine.createSpyObj<InventoryApiService>('InventoryApiService', [
      'listProducts',
      'listWarehouses',
      'listStockBalances',
    ]);
    api.listProducts.and.returnValue(of([{
      id: 'product-1',
      sku: 'CAF-001',
      name: 'Café',
      category: 'Mercearia',
      unit: 'PACKAGE',
      minimumStock: 2,
      active: true,
    } as Product]));
    api.listWarehouses.and.returnValue(of([{
      id: 'warehouse-1',
      code: 'WH-01',
      name: 'Principal',
      location: 'Loja',
    } as Warehouse]));
    api.listStockBalances.and.returnValue(of([]));
    auth = jasmine.createSpyObj<AuthService>('AuthService', ['hasAnyRole']);
    Object.defineProperty(auth, 'username', { value: () => 'operador' });
    auth.hasAnyRole.and.returnValue(true);

    await TestBed.configureTestingModule({
      imports: [MovementPage],
      providers: [
        { provide: InventoryApiService, useValue: api },
        { provide: AuthService, useValue: auth },
      ],
    }).compileComponents();
  });

  it('shows unit cost only for entries', () => {
    const fixture = TestBed.createComponent(MovementPage);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('#unitCost')).not.toBeNull();

    fixture.componentInstance.mode = 'EXIT';
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('#unitCost')).toBeNull();

    fixture.componentInstance.mode = 'ADJUSTMENT';
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('#unitCost')).toBeNull();
  });

  it('shows a destination warehouse only for transfers', () => {
    const fixture = TestBed.createComponent(MovementPage);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('#destinationWarehouseId')).toBeNull();

    fixture.componentInstance.mode = 'TRANSFER';
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('#destinationWarehouseId')).not.toBeNull();
    expect(fixture.nativeElement.querySelector('#unitCost')).toBeNull();
  });

  it('finds products by name or SKU and stores the selected SKU', () => {
    const fixture = TestBed.createComponent(MovementPage);
    fixture.detectChanges();

    fixture.componentInstance.form.product = 'café';
    expect(fixture.componentInstance.matchingProducts().map((product) => product.sku))
      .toEqual(['CAF-001']);

    fixture.componentInstance.form.product = 'CAF';
    expect(fixture.componentInstance.matchingProducts().map((product) => product.sku))
      .toEqual(['CAF-001']);

    fixture.componentInstance.selectProduct(fixture.componentInstance.matchingProducts()[0]);
    expect(fixture.componentInstance.form.product).toBe('CAF-001');
  });
});
