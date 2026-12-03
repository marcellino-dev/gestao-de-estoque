import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { InventoryApiService } from './inventory-api.service';

describe('InventoryApiService', () => {
  let service: InventoryApiService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [InventoryApiService, provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(InventoryApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('requests the product catalog through the versioned API', () => {
    service.listProducts().subscribe((products) => {
      expect(products).toEqual([]);
    });

    const request = http.expectOne('/api/v1/products');
    expect(request.request.method).toBe('GET');
    request.flush([]);
  });

  it('resolves scanned codes through the scan endpoint with the code as a query parameter', () => {
    const code = 'SKU+special&value';
    service.resolveScannedCode(code).subscribe((result) => {
      expect(result.product.sku).toBe('SKU-1');
      expect(result.totalStock).toBe(4);
    });

    const request = http.expectOne(
      (candidate) =>
        candidate.url === '/api/v1/products/scan'
        && candidate.params.get('codigo') === code,
    );
    expect(request.request.method).toBe('GET');
    request.flush({
      product: { id: 'product-1', sku: 'SKU-1' },
      totalStock: 4,
      stockByWarehouse: [],
    });
  });

  it('preserves a not-found response from the scan endpoint', () => {
    let status = 0;
    service.resolveScannedCode('UNKNOWN').subscribe({
      error: (error: { status: number }) => (status = error.status),
    });

    http.expectOne('/api/v1/products/scan?codigo=UNKNOWN').flush(
      { detail: 'Produto não encontrado.' },
      { status: 404, statusText: 'Not Found' },
    );
    expect(status).toBe(404);
  });

  it('preserves an invalid-code response from the scan endpoint', () => {
    let status = 0;
    service.resolveScannedCode('bad-code').subscribe({
      error: (error: { status: number }) => (status = error.status),
    });

    http.expectOne('/api/v1/products/scan?codigo=bad-code').flush(
      { detail: 'Código lido inválido.' },
      { status: 400, statusText: 'Bad Request' },
    );
    expect(status).toBe(400);
  });

  it('sends statement filters and pagination as query parameters', () => {
    service
      .statement({
        sku: 'SKU-1',
        type: 'EXIT',
        page: 2,
        size: 10,
      })
      .subscribe((result) => {
        expect(result.totalElements).toBe(0);
      });

    const request = http.expectOne(
      (candidate) =>
        candidate.url === '/api/v1/stock-movements' &&
        candidate.params.get('sku') === 'SKU-1' &&
        candidate.params.get('type') === 'EXIT' &&
        candidate.params.get('page') === '2' &&
        candidate.params.get('size') === '10',
    );
    expect(request.request.method).toBe('GET');
    request.flush({ content: [], page: 2, size: 10, totalElements: 0, totalPages: 0 });
  });
});
