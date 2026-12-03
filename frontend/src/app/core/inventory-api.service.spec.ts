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
