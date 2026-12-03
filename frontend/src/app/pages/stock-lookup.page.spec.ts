import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { BarcodeScannerService } from '../core/barcode-scanner.service';
import { InventoryApiService } from '../core/inventory-api.service';
import { StockLookupPage } from './stock-lookup.page';

describe('StockLookupPage', () => {
  let api: jasmine.SpyObj<InventoryApiService>;
  let scanner: jasmine.SpyObj<BarcodeScannerService>;

  beforeEach(async () => {
    api = jasmine.createSpyObj<InventoryApiService>(
      'InventoryApiService',
      ['listWarehouses', 'resolveScannedCode'],
    );
    api.listWarehouses.and.returnValue(of([{
      id: 'warehouse-1',
      code: 'WH-01',
      name: 'Principal',
      location: 'Loja',
    }]));
    api.resolveScannedCode.and.returnValue(of({
      product: {
        id: 'product-1',
        sku: 'CAF-001',
        codigoBarras: '4006381333931',
        name: 'Café',
        category: 'Mercearia',
        unit: 'PACKAGE',
        minimumStock: 5,
        active: true,
      },
      totalStock: 3,
      stockByWarehouse: [{
        sku: 'CAF-001',
        warehouseId: 'warehouse-1',
        quantity: 3,
        averageUnitCost: 2.5,
      }],
    }));
    scanner = jasmine.createSpyObj<BarcodeScannerService>('BarcodeScannerService', ['scan']);

    await TestBed.configureTestingModule({
      imports: [StockLookupPage],
      providers: [
        { provide: InventoryApiService, useValue: api },
        { provide: BarcodeScannerService, useValue: scanner },
      ],
    }).compileComponents();
  });

  it('displays the stock status and warehouse balance for a scanned product', () => {
    const fixture = TestBed.createComponent(StockLookupPage);
    fixture.detectChanges();

    fixture.componentInstance.resolveCode('4006381333931');
    fixture.detectChanges();

    expect(api.resolveScannedCode).toHaveBeenCalledWith('4006381333931');
    expect(fixture.componentInstance.result()?.totalStock).toBe(3);
    expect(fixture.componentInstance.isBelowMinimum(fixture.componentInstance.result()!)).toBeTrue();
    expect(fixture.nativeElement.textContent).toContain('Estoque baixo');
    expect(fixture.nativeElement.textContent).toContain('WH-01 — Principal');
  });
});
