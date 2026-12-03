import { HttpErrorResponse } from '@angular/common/http';
import {
  AfterViewInit,
  Component,
  ElementRef,
  OnInit,
  ViewChild,
  inject,
  signal,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { apiErrorMessage } from '../core/api-error';
import { ProductScanResponse, Warehouse } from '../core/api.models';
import { InventoryApiService } from '../core/inventory-api.service';
import { BarcodeScannerComponent } from '../shared/barcode-scanner.component';

@Component({
  standalone: true,
  selector: 'app-stock-lookup-page',
  imports: [FormsModule, BarcodeScannerComponent],
  template: `
    <section class="page-heading">
      <div>
        <h1>Consulta rápida de saldo</h1>
        <p>Digite um SKU ou leia o código de barras/QR para consultar o estoque.</p>
      </div>
    </section>

    @if (error()) {
      <div class="notice notice-error" role="alert">{{ error() }}</div>
    }

    @if (scannerOpen()) {
      <app-barcode-scanner
        (codeRead)="resolveCode($event)"
        (closed)="closeScanner()"
      />
    }

    <form class="card" (ngSubmit)="resolveCode(code)">
      <div class="field code-field">
        <label for="stockLookupCode">Código, SKU ou código de barras</label>
        <div class="scan-actions">
          <input
            #codeInput
            id="stockLookupCode"
            name="stockLookupCode"
            [(ngModel)]="code"
            (keydown)="resolveCodeFromKeyboard($event)"
            placeholder="Digite ou leia o código e pressione Enter"
            autocomplete="off"
            autofocus
          />
          <button class="button button-quiet" type="button" (click)="scannerOpen.set(true)">
            Escanear
          </button>
        </div>
      </div>
      <div class="form-actions">
        <button class="button button-primary" type="submit" [disabled]="loading()">
          {{ loading() ? 'Consultando…' : 'Consultar saldo' }}
        </button>
      </div>
    </form>

    @if (result(); as scan) {
      <section class="card result-card">
        <div class="result-heading">
          <div>
            <h2>{{ scan.product.name }}</h2>
            <p class="muted">
              SKU {{ scan.product.sku }}
              @if (scan.product.codigoBarras) { · {{ scan.product.codigoBarras }} }
            </p>
          </div>
          <span class="badge" [class.badge-warning]="isBelowMinimum(scan)" [class.badge-neutral]="!isBelowMinimum(scan)">
            {{ isBelowMinimum(scan) ? 'Estoque baixo' : 'Normal' }}
          </span>
        </div>
        <p>
          Saldo total <strong>{{ scan.totalStock }} {{ scan.product.unit }}</strong>
          · Estoque mínimo <strong>{{ scan.product.minimumStock }} {{ scan.product.unit }}</strong>
        </p>
        <h3>Saldo por depósito</h3>
        @if (scan.stockByWarehouse.length === 0) {
          <p class="muted">Sem saldo registrado em depósitos.</p>
        } @else {
          <ul>
            @for (balance of scan.stockByWarehouse; track balance.warehouseId) {
              <li>
                <span>{{ warehouseName(balance.warehouseId) }}</span>
                <strong>{{ balance.quantity }} {{ scan.product.unit }}</strong>
              </li>
            }
          </ul>
        }
      </section>
    }
  `,
  styles: `
    .code-field { max-width: 42rem; }
    .scan-actions { align-items: center; display: flex; gap: 0.4rem; }
    .scan-actions input { min-width: 0; }
    .result-card { margin-top: 1rem; }
    .result-heading { align-items: flex-start; display: flex; gap: 1rem; justify-content: space-between; }
    .result-heading h2 { margin: 0 0 0.25rem; }
    .result-card h3 { font-size: 1rem; margin-bottom: 0.5rem; }
    .result-card ul { list-style: none; margin: 0; padding: 0; }
    .result-card li { border-top: 1px solid #e7ede9; display: flex; justify-content: space-between; padding: 0.7rem 0; }
  `,
})
export class StockLookupPage implements AfterViewInit, OnInit {
  private readonly api = inject(InventoryApiService);

  @ViewChild('codeInput') private codeInput?: ElementRef<HTMLInputElement>;
  readonly scannerOpen = signal(false);
  readonly loading = signal(false);
  readonly error = signal('');
  readonly result = signal<ProductScanResponse | null>(null);
  readonly warehouses = signal<Warehouse[]>([]);
  code = '';

  ngAfterViewInit(): void {
    this.codeInput?.nativeElement.focus();
  }

  ngOnInit(): void {
    this.api.listWarehouses().subscribe({
      next: (warehouses) => this.warehouses.set(warehouses),
      error: (error: unknown) => this.error.set(apiErrorMessage(error)),
    });
  }

  resolveCodeFromKeyboard(event: Event): void {
    if (!('key' in event) || event.key !== 'Enter') return;
    event.preventDefault();
    const target = event.target;
    if (target instanceof HTMLInputElement) this.code = target.value;
    this.resolveCode(this.code);
  }

  resolveCode(value: string): void {
    const code = value.trim();
    if (!code) return;
    this.code = code;
    this.error.set('');
    this.loading.set(true);
    this.api.resolveScannedCode(code).subscribe({
      next: (result) => {
        this.result.set(result);
        this.loading.set(false);
        this.codeInput?.nativeElement.focus();
      },
      error: (error: unknown) => {
        this.error.set(error instanceof HttpErrorResponse && error.status === 404
          ? `Produto não encontrado para o código ${code}`
          : apiErrorMessage(error));
        this.loading.set(false);
        this.codeInput?.nativeElement.focus();
      },
    });
  }

  closeScanner(): void {
    this.scannerOpen.set(false);
    queueMicrotask(() => this.codeInput?.nativeElement.focus());
  }

  isBelowMinimum(scan: ProductScanResponse): boolean {
    return scan.totalStock < scan.product.minimumStock;
  }

  warehouseName(id: string): string {
    const warehouse = this.warehouses().find((item) => item.id === id);
    return warehouse ? `${warehouse.code} — ${warehouse.name}` : id;
  }
}
