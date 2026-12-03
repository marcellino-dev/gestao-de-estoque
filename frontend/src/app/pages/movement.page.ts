import { HttpErrorResponse } from '@angular/common/http';
import {
  AfterViewChecked,
  Component,
  ElementRef,
  inject,
  OnInit,
  signal,
  ViewChild,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { apiErrorMessage } from '../core/api-error';
import {
  AdjustmentDirection,
  Product,
  StockBalance,
  Warehouse,
} from '../core/api.models';
import {
  AdjustmentRequest,
  EntryRequest,
  ExitRequest,
  InventoryApiService,
  TransferRequest,
} from '../core/inventory-api.service';
import { AuthService } from '../core/auth.service';
import { BarcodeScannerComponent } from '../shared/barcode-scanner.component';

type MovementMode = 'ENTRY' | 'EXIT' | 'ADJUSTMENT' | 'TRANSFER';

@Component({
  standalone: true,
  selector: 'app-movement-page',
  imports: [FormsModule, BarcodeScannerComponent],
  template: `
    <section class="page-heading">
      <div>
        <h1>Registrar movimentação</h1>
        <p>Registre cada alteração de estoque com responsável e justificativa.</p>
      </div>
    </section>

    @if (error()) {
      <div class="notice notice-error" role="alert">{{ error() }}</div>
    }
    @if (success()) {
      <div class="notice notice-success" role="status">{{ success() }}</div>
    }
    @if (loadingReferences()) {
      <p class="empty-state">Carregando produtos e depósitos…</p>
    } @else {
      <form class="card" (ngSubmit)="submit()">
        @if (scannerOpen()) {
          <app-barcode-scanner
            (codeRead)="resolveProductCode($event)"
            (closed)="closeScanner()"
          />
        }
        <div class="form-grid">
          <div class="field">
            <label for="movementType">Tipo de movimentação</label>
            <select id="movementType" name="movementType" [(ngModel)]="mode">
              <option value="ENTRY">Entrada</option>
              <option value="EXIT">Saída</option>
              <option value="TRANSFER">Transferência</option>
              @if (isAdmin()) {
                <option value="ADJUSTMENT">Ajuste de inventário</option>
              }
            </select>
          </div>
          <div class="field">
            <label for="sku">Produto, SKU ou código lido</label>
            <div class="product-scan-actions">
              <input
                id="sku"
                name="sku"
                [(ngModel)]="form.product"
                (ngModelChange)="error.set('')"
                (keydown)="resolveProductCodeFromKeyboard($event)"
                placeholder="Digite ou leia um código e pressione Enter"
                autocomplete="off"
                autofocus
                required
                #productInput
                #productField="ngModel"
              />
              <button class="button button-quiet" type="button" (click)="scannerOpen.set(true)">
                Escanear
              </button>
            </div>
            @if (productField.touched && productField.invalid) {
              <small class="field-error">Selecione um produto.</small>
            } @else if (form.product && !selectedProduct()) {
              @if (matchingProducts().length > 0) {
                <div class="autocomplete-results" role="listbox" aria-label="Produtos encontrados">
                  @for (product of matchingProducts(); track product.id) {
                    <button class="autocomplete-option" type="button" (click)="selectProduct(product)">
                      <strong>{{ product.sku }}</strong> — {{ product.name }}
                    </button>
                  }
                </div>
              } @else {
                <small class="field-error">Nenhum produto encontrado.</small>
              }
            }
          </div>

          @if (mode === 'TRANSFER') {
            <div class="field">
              <label for="sourceWarehouseId">Depósito de origem</label>
              <select id="sourceWarehouseId" name="sourceWarehouseId" [(ngModel)]="form.warehouseId" required #warehouseField="ngModel">
                <option value="">Selecione o depósito</option>
                @for (warehouse of warehouses(); track warehouse.id) {
                  <option [value]="warehouse.id">{{ warehouse.code }} — {{ warehouse.name }}</option>
                }
              </select>
              @if (warehouseField.touched && warehouseField.invalid) {
                <small class="field-error">Selecione o depósito de origem.</small>
              }
            </div>
            <div class="field">
              <label for="destinationWarehouseId">Depósito de destino</label>
              <select id="destinationWarehouseId" name="destinationWarehouseId" [(ngModel)]="form.destinationWarehouseId" required>
                <option value="">Selecione o depósito</option>
                @for (warehouse of warehouses(); track warehouse.id) {
                  <option [value]="warehouse.id" [disabled]="warehouse.id === form.warehouseId">
                    {{ warehouse.code }} — {{ warehouse.name }}
                  </option>
                }
              </select>
            </div>
          } @else {
            <div class="field">
              <label for="warehouseId">Depósito</label>
              <select id="warehouseId" name="warehouseId" [(ngModel)]="form.warehouseId" required #warehouseField="ngModel">
                <option value="">Selecione o depósito</option>
                @for (warehouse of warehouses(); track warehouse.id) {
                  <option [value]="warehouse.id">{{ warehouse.code }} — {{ warehouse.name }}</option>
                }
              </select>
              @if (warehouseField.touched && warehouseField.invalid) {
                <small class="field-error">Selecione um depósito.</small>
              }
            </div>
          }

          <div class="field">
            <label for="quantity">Quantidade</label>
            <input
              id="quantity"
              name="quantity"
              type="number"
              min="0.0001"
              [step]="selectedProduct()?.unit === 'UNIT' || selectedProduct()?.unit === 'BOX' || selectedProduct()?.unit === 'PACKAGE' ? '1' : 'any'"
              [(ngModel)]="form.quantity"
              required
              #quantityInput
              #quantityField="ngModel"
            />
            @if (quantityField.touched && quantityField.invalid) {
              <small class="field-error">Informe uma quantidade positiva.</small>
            }
          </div>

          @if (mode === 'ENTRY') {
            <div class="field">
              <label for="unitCost">Custo unitário</label>
              <input
                id="unitCost"
                name="unitCost"
                type="number"
                min="0"
                step="0.01"
                [(ngModel)]="form.unitCost"
                required
                #costField="ngModel"
              />
              @if (costField.touched && costField.invalid) {
                <small class="field-error">Informe um custo unitário válido.</small>
              }
            </div>
          }

          @if (mode === 'ADJUSTMENT') {
            <div class="field">
              <label for="direction">Direção do ajuste</label>
              <select id="direction" name="direction" [(ngModel)]="direction">
                <option value="INCREASE">Aumentar saldo</option>
                <option value="DECREASE">Diminuir saldo</option>
              </select>
            </div>
          }

          <div class="field">
            <label for="responsible">Responsável</label>
            <input id="responsible" name="responsible" [(ngModel)]="form.responsible" required maxlength="160" #responsibleField="ngModel" />
            @if (responsibleField.touched && responsibleField.invalid) {
              <small class="field-error">Informe o responsável.</small>
            }
          </div>
          <div class="field">
            <label for="reason">{{ mode === 'ADJUSTMENT' ? 'Motivo obrigatório do ajuste' : 'Motivo' }}</label>
            <input id="reason" name="reason" [(ngModel)]="form.reason" required maxlength="500" #reasonField="ngModel" />
            @if (reasonField.touched && reasonField.invalid) {
              <small class="field-error">Informe o motivo.</small>
            }
          </div>
        </div>

        @if (selectedProduct()) {
          <p class="stock-hint">
            Saldo total atual:
            <strong>{{ selectedTotalStock() }} {{ selectedProduct()?.unit }}</strong>.
            Saldo em {{ selectedWarehouse()?.name || 'selecione um depósito' }}:
            <strong>{{ selectedStock() }} {{ selectedProduct()?.unit }}</strong>
          </p>
        }
        <div class="form-actions">
          <button class="button button-primary" type="submit" [disabled]="loading">
            {{ loading ? 'Registrando…' : 'Registrar movimentação' }}
          </button>
        </div>
      </form>
    }
  `,
  styles: `
    .field-error { color: #982f20; }
    .stock-hint { color: #51665a; margin: 1rem 0 0; }
    .product-scan-actions { align-items: center; display: flex; gap: 0.4rem; }
    .product-scan-actions input { min-width: 0; }
    .product-scan-actions .button { flex: 0 0 auto; }
    .autocomplete-results { background: #fff; border: 1px solid #cad7cf; border-radius: 0.5rem; display: grid; max-height: 14rem; overflow: auto; }
    .autocomplete-option { background: #fff; border-radius: 0; color: #294136; padding: 0.65rem; text-align: left; }
    .autocomplete-option:hover { background: #eef5f0; }
  `,
})
export class MovementPage implements AfterViewChecked, OnInit {
  private readonly api = inject(InventoryApiService);
  private readonly auth = inject(AuthService);

  readonly products = signal<Product[]>([]);
  readonly warehouses = signal<Warehouse[]>([]);
  readonly balances = signal<StockBalance[]>([]);
  readonly loadingReferences = signal(true);
  readonly error = signal('');
  readonly success = signal('');
  readonly scannerOpen = signal(false);

  @ViewChild('quantityInput') private quantityInput?: ElementRef<HTMLInputElement>;
  @ViewChild('productInput') private productInput?: ElementRef<HTMLInputElement>;
  private initialCodeFocusApplied = false;
  mode: MovementMode = 'ENTRY';
  direction: AdjustmentDirection = 'INCREASE';
  loading = false;
  form = {
    product: '',
    warehouseId: '',
    destinationWarehouseId: '',
    quantity: '',
    unitCost: '',
    responsible: this.auth.username(),
    reason: '',
  };

  ngOnInit(): void {
    forkJoin({
      products: this.api.listProducts(),
      warehouses: this.api.listWarehouses(),
      balances: this.api.listStockBalances(),
    }).subscribe({
      next: (data) => {
        this.products.set(data.products);
        this.warehouses.set(data.warehouses);
        this.balances.set(data.balances);
        this.loadingReferences.set(false);
      },
      error: (error: unknown) => {
        this.error.set(apiErrorMessage(error));
        this.loadingReferences.set(false);
      },
    });
  }

  ngAfterViewChecked(): void {
    if (!this.loadingReferences() && !this.initialCodeFocusApplied) {
      this.initialCodeFocusApplied = true;
      this.productInput?.nativeElement.focus();
    }
  }

  activeProducts(): Product[] {
    return this.products().filter((product) => product.active);
  }

  matchingProducts(): Product[] {
    const query = this.form.product.trim().toLocaleLowerCase();
    if (query.length < 2) return [];
    return this.activeProducts().filter((product) =>
      product.sku.toLocaleLowerCase().includes(query)
      || product.name.toLocaleLowerCase().includes(query),
    ).slice(0, 8);
  }

  selectProduct(product: Product): void {
    this.form.product = product.sku;
    this.error.set('');
  }

  selectedProduct(): Product | undefined {
    const query = this.form.product.trim().toLocaleLowerCase();
    if (!query) return undefined;
    return this.activeProducts().find((product) =>
      [
        product.sku,
        product.name,
        `${product.sku} — ${product.name}`,
      ].some((value) => value.toLocaleLowerCase() === query),
    );
  }

  selectedWarehouse(): Warehouse | undefined {
    return this.warehouses().find((warehouse) => warehouse.id === this.form.warehouseId);
  }

  selectedStock(): number {
    const product = this.selectedProduct();
    if (!product || !this.form.warehouseId) return 0;
    return this.balances().find(
      (balance) => balance.sku === product.sku && balance.warehouseId === this.form.warehouseId,
    )?.quantity ?? 0;
  }

  selectedTotalStock(): number {
    const product = this.selectedProduct();
    if (!product) return 0;
    return this.balances()
      .filter((balance) => balance.sku === product.sku)
      .reduce((total, balance) => total + balance.quantity, 0);
  }

  resolveProductCodeFromKeyboard(event: Event): void {
    if (!('key' in event) || event.key !== 'Enter') return;
    event.preventDefault();
    const target = event.target;
    if (target instanceof HTMLInputElement) this.form.product = target.value;
    this.resolveProductCode(this.form.product);
  }

  resolveProductCode(value: string): void {
    const code = value.trim();
    this.form.product = code;
    if (!code) return;

    this.error.set('');
    this.api.resolveScannedCode(code).subscribe({
      next: (result) => {
        if (!result.product.active) {
          this.error.set('Produto inativo não pode receber movimentação.');
          return;
        }
        this.form.product = result.product.sku;
        this.products.update((products) =>
          products.some((product) => product.id === result.product.id)
            ? products
            : [...products, result.product],
        );
        this.balances.set(result.stockByWarehouse);
        this.quantityInput?.nativeElement.focus();
      },
      error: (error: unknown) => {
        this.error.set(error instanceof HttpErrorResponse && error.status === 404
          ? `Produto não encontrado para o código ${code}`
          : apiErrorMessage(error));
        this.productInput?.nativeElement.focus();
      },
    });
  }

  closeScanner(): void {
    this.scannerOpen.set(false);
    if (!this.selectedProduct()) {
      queueMicrotask(() => this.productInput?.nativeElement.focus());
    }
  }

  isAdmin(): boolean {
    return this.auth.hasAnyRole(['ADMIN']);
  }

  submit(): void {
    const product = this.selectedProduct();
    if (!product) {
      this.error.set('Selecione um produto cadastrado na lista.');
      return;
    }
    if (this.mode === 'TRANSFER' && this.form.warehouseId === this.form.destinationWarehouseId) {
      this.error.set('Os depósitos de origem e destino devem ser diferentes.');
      return;
    }
    if (this.mode === 'ADJUSTMENT' && !this.isAdmin()) {
      this.error.set('Somente ADMIN pode registrar ajustes.');
      return;
    }

    this.error.set('');
    this.success.set('');
    this.loading = true;
    const sourceWarehouseId = this.form.warehouseId;
    const destinationWarehouseId = this.form.destinationWarehouseId;
    const common = {
      sku: product.sku,
      quantity: Number(this.form.quantity),
      responsible: this.form.responsible.trim(),
      reason: this.form.reason.trim(),
    };

    this.sendMovement(common).subscribe({
      next: () => this.refreshAfterMovement(
        product,
        sourceWarehouseId,
        destinationWarehouseId,
      ),
      error: (error: unknown) => {
        this.error.set(apiErrorMessage(error));
        this.loading = false;
      },
    });
  }

  private sendMovement(common: Pick<EntryRequest, 'sku' | 'quantity' | 'responsible' | 'reason'>) {
    switch (this.mode) {
      case 'ENTRY': {
        const request: EntryRequest = {
          ...common,
          warehouseId: this.form.warehouseId,
          unitCost: Number(this.form.unitCost),
        };
        return this.api.registerEntry(request);
      }
      case 'EXIT': {
        const request: ExitRequest = { ...common, warehouseId: this.form.warehouseId };
        return this.api.registerExit(request);
      }
      case 'ADJUSTMENT': {
        const request: AdjustmentRequest = {
          ...common,
          warehouseId: this.form.warehouseId,
          direction: this.direction,
        };
        return this.api.registerAdjustment(request);
      }
      case 'TRANSFER': {
        const request: TransferRequest = {
          ...common,
          sourceWarehouseId: this.form.warehouseId,
          destinationWarehouseId: this.form.destinationWarehouseId,
        };
        return this.api.transfer(request);
      }
      default:
        throw new Error('Tipo de movimentação não suportado');
    }
  }

  private refreshAfterMovement(
    product: Product,
    sourceWarehouseId: string,
    destinationWarehouseId: string,
  ): void {
    this.api.listStockBalances().subscribe({
      next: (balances) => {
        this.balances.set(balances);
        const source = this.balanceQuantity(balances, product.sku, sourceWarehouseId);
        const destination = this.mode === 'TRANSFER'
          ? this.balanceQuantity(balances, product.sku, destinationWarehouseId)
          : null;
        this.success.set(destination === null
          ? `${product.name}: novo saldo ${source} ${product.unit}.`
          : `Transferência registrada. Saldo na origem: ${source}; no destino: ${destination} ${product.unit}.`);
        this.resetForm();
        this.loading = false;
      },
      error: (error: unknown) => {
        this.error.set(`Movimentação registrada, mas o saldo não pôde ser atualizado: ${apiErrorMessage(error)}`);
        this.loading = false;
      },
    });
  }

  private balanceQuantity(balances: StockBalance[], sku: string, warehouseId: string): number {
    return balances.find((balance) => balance.sku === sku && balance.warehouseId === warehouseId)
      ?.quantity ?? 0;
  }

  private resetForm(): void {
    this.form.product = '';
    this.form.warehouseId = '';
    this.form.destinationWarehouseId = '';
    this.form.quantity = '';
    this.form.unitCost = '';
    this.form.reason = '';
    this.mode = 'ENTRY';
  }
}
