import { TestBed } from '@angular/core/testing';
import { HttpErrorResponse } from '@angular/common/http';
import { of, Subject, throwError } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { Product, Warehouse } from '../core/api.models';
import { BarcodeScannerService } from '../core/barcode-scanner.service';
import { InventoryApiService } from '../core/inventory-api.service';
import { MovementPage } from './movement.page';

describe('MovementPage conditional fields', () => {
  let api: jasmine.SpyObj<InventoryApiService>;
  let auth: jasmine.SpyObj<AuthService>;
  let barcodeScanner: jasmine.SpyObj<BarcodeScannerService>;
  let scanCodes: Subject<string>;

  beforeEach(async () => {
    api = jasmine.createSpyObj<InventoryApiService>('InventoryApiService', [
      'listProducts',
      'listWarehouses',
      'listStockBalances',
      'resolveScannedCode',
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
    api.resolveScannedCode.and.returnValue(of({
      product: {
        id: 'product-1',
        sku: 'CAF-001',
        name: 'Café',
        category: 'Mercearia',
        unit: 'PACKAGE',
        minimumStock: 2,
        active: true,
        codigoBarras: '7891234567895',
      },
      totalStock: 6,
      stockByWarehouse: [{
        sku: 'CAF-001',
        warehouseId: 'warehouse-1',
        quantity: 6,
        averageUnitCost: 3,
      }],
    }));
    barcodeScanner = jasmine.createSpyObj<BarcodeScannerService>(
      'BarcodeScannerService',
      ['scan'],
    );
    scanCodes = new Subject<string>();
    barcodeScanner.scan.and.returnValue(scanCodes.asObservable());
    auth = jasmine.createSpyObj<AuthService>('AuthService', ['hasAnyRole']);
    Object.defineProperty(auth, 'username', { value: () => 'operador' });
    auth.hasAnyRole.and.returnValue(true);

    await TestBed.configureTestingModule({
      imports: [MovementPage],
      providers: [
        { provide: InventoryApiService, useValue: api },
        { provide: AuthService, useValue: auth },
        { provide: BarcodeScannerService, useValue: barcodeScanner },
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

  it('resolves the scanner code and updates the selected product and balance', () => {
    const fixture = TestBed.createComponent(MovementPage);
    fixture.detectChanges();

    fixture.componentInstance.resolveProductCode('7891234567895');
    fixture.detectChanges();

    expect(api.resolveScannedCode).toHaveBeenCalledWith('7891234567895');
    expect(fixture.componentInstance.form.product).toBe('CAF-001');
    expect(fixture.componentInstance.selectedTotalStock()).toBe(6);
  });

  it('shows a useful message when a scanned code does not match a product', () => {
    api.resolveScannedCode.and.returnValue(
      throwError(() => new HttpErrorResponse({ status: 404 })),
    );
    const fixture = TestBed.createComponent(MovementPage);
    fixture.detectChanges();

    fixture.componentInstance.resolveProductCode('UNKNOWN');

    expect(fixture.componentInstance.error()).toBe('Produto não encontrado para o código UNKNOWN');
  });

  it('fills the movement product when the camera scanner emits a code', async () => {
    const track = {
      getSettings: () => ({ deviceId: 'camera-1' }),
      getCapabilities: () => ({}),
      stop: jasmine.createSpy('stop'),
    } as unknown as MediaStreamTrack;
    const stream = new MediaStream();
    spyOn(stream, 'getVideoTracks').and.returnValue([track]);
    spyOn(stream, 'getTracks').and.returnValue([track]);
    spyOn(navigator.mediaDevices, 'getUserMedia').and.returnValue(Promise.resolve(stream));
    spyOn(navigator.mediaDevices, 'enumerateDevices').and.returnValue(Promise.resolve([]));
    spyOn(HTMLMediaElement.prototype, 'play').and.returnValue(Promise.resolve());
    const fixture = TestBed.createComponent(MovementPage);
    fixture.detectChanges();
    fixture.componentInstance.scannerOpen.set(true);
    fixture.detectChanges();
    await fixture.whenStable();

    scanCodes.next('4006381333931');
    fixture.detectChanges();

    expect(api.resolveScannedCode).toHaveBeenCalledWith('4006381333931');
    expect(fixture.componentInstance.form.product).toBe('CAF-001');
    expect(fixture.componentInstance.scannerOpen()).toBeFalse();
    expect(track.stop).toHaveBeenCalled();
  });

  it('resolves a fast keyboard-scanner input when Enter is received', async () => {
    const fixture = TestBed.createComponent(MovementPage);
    fixture.detectChanges();
    const input = fixture.nativeElement.querySelector('#sku') as HTMLInputElement;
    input.value = 'CAF-001';
    input.dispatchEvent(new Event('input', { bubbles: true }));
    fixture.detectChanges();
    await fixture.whenStable();
    input.value = 'CAF-001';
    const enter = new KeyboardEvent('keydown', {
      key: 'Enter',
      bubbles: true,
      cancelable: true,
    });
    input.dispatchEvent(enter);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    await fixture.whenStable();

    expect(api.resolveScannedCode).toHaveBeenCalledWith('CAF-001');
    expect(fixture.componentInstance.form.product).toBe('CAF-001');
  });
});
