import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { forkJoin, Observable } from 'rxjs';
import * as QRCode from 'qrcode';
import { apiErrorMessage } from '../core/api-error';
import { Product, Supplier, UnitOfMeasure, Warehouse } from '../core/api.models';
import {
  InventoryApiService,
  RegisterProductRequest,
} from '../core/inventory-api.service';
import { BarcodeScannerComponent } from '../shared/barcode-scanner.component';

type CatalogTab = 'products' | 'warehouses' | 'suppliers';

@Component({
  standalone: true,
  selector: 'app-catalog-page',
  imports: [FormsModule, BarcodeScannerComponent],
  template: `
    <section class="page-heading">
      <div>
        <h1>Cadastros</h1>
        <p>Gerencie produtos, depósitos e fornecedores. Acesso restrito ao ADMIN.</p>
      </div>
      <button class="button button-quiet" type="button" (click)="load()">Atualizar listas</button>
    </section>

    @if (error()) {
      <div class="notice notice-error" role="alert">{{ error() }}</div>
    }
    @if (success()) {
      <div class="notice notice-success" role="status">{{ success() }}</div>
    }

    <div class="catalog-tabs" role="tablist" aria-label="Tipo de cadastro">
      <button class="button" [class.button-primary]="tab() === 'products'" type="button" (click)="tab.set('products')">
        Produtos
      </button>
      <button class="button" [class.button-primary]="tab() === 'warehouses'" type="button" (click)="tab.set('warehouses')">
        Depósitos
      </button>
      <button class="button" [class.button-primary]="tab() === 'suppliers'" type="button" (click)="tab.set('suppliers')">
        Fornecedores
      </button>
    </div>

    @if (tab() === 'products') {
      @if (scannerOpen()) {
        <app-barcode-scanner
          (codeRead)="productForm.codigoBarras = $event; scannerOpen.set(false)"
          (closed)="scannerOpen.set(false)"
        />
      }
      <section class="card catalog-form">
        <h2>{{ editingProductId() ? 'Editar produto' : 'Novo produto' }}</h2>
        <form (ngSubmit)="saveProduct()">
          <div class="form-grid">
            <div class="field">
              <label for="productSku">SKU</label>
              <input
                id="productSku"
                name="productSku"
                [(ngModel)]="productForm.sku"
                required
                maxlength="64"
                [disabled]="!!editingProductId()"
                #skuField="ngModel"
              />
              @if (skuField.invalid && skuField.touched) {
                <small class="field-error">Informe um SKU válido.</small>
              }
            </div>
            <div class="field">
              <label for="productName">Nome</label>
              <input id="productName" name="productName" [(ngModel)]="productForm.name" required maxlength="160" #nameField="ngModel" />
              @if (nameField.invalid && nameField.touched) {
                <small class="field-error">Nome é obrigatório.</small>
              }
            </div>
            <div class="field">
              <label for="productCategory">Categoria</label>
              <input id="productCategory" name="productCategory" [(ngModel)]="productForm.category" required maxlength="120" />
            </div>
            <div class="field">
              <label for="productBarcode">Código de barras (opcional)</label>
              <div class="product-scan-actions">
                <input
                  id="productBarcode"
                  name="productBarcode"
                  [(ngModel)]="productForm.codigoBarras"
                  maxlength="14"
                  inputmode="numeric"
                  placeholder="EAN-13, EAN-8 ou UPC-A"
                />
                <button class="button button-quiet" type="button" (click)="scannerOpen.set(true)">
                  Escanear
                </button>
              </div>
              @if (productForm.codigoBarras && barcodeValid() === false) {
                <small class="field-error">Código inválido. Confira o formato e o dígito verificador.</small>
              } @else if (productForm.codigoBarras && barcodeValid()) {
                <small class="field-valid">Código válido.</small>
              }
            </div>
            <div class="field">
              <label for="productUnit">Unidade de medida</label>
              <select id="productUnit" name="productUnit" [(ngModel)]="productForm.unit" required [disabled]="!!editingProductId()">
                @for (unit of units; track unit.value) {
                  <option [value]="unit.value">{{ unit.label }}</option>
                }
              </select>
            </div>
            <div class="field">
              <label for="minimumStock">Estoque mínimo</label>
              <input id="minimumStock" name="minimumStock" type="number" min="0" step="0.0001" [(ngModel)]="productForm.minimumStock" required />
            </div>
          </div>
          <div class="form-actions">
            <button class="button button-primary" type="submit" [disabled]="saving()">
              {{ editingProductId() ? 'Salvar alterações' : 'Cadastrar produto' }}
            </button>
            @if (editingProductId()) {
              <button class="button button-quiet" type="button" (click)="resetProductForm()">Cancelar edição</button>
            }
          </div>
        </form>
      </section>

      <section class="card catalog-list">
        <h2>Produtos cadastrados</h2>
        @if (products().length === 0) {
          <p class="empty-state">Nenhum produto cadastrado.</p>
        } @else {
          <div class="table-wrap">
            <table>
              <thead><tr><th>SKU</th><th>Produto</th><th>Código de barras</th><th>Unidade</th><th>Estoque mínimo</th><th>Situação</th><th>Ações</th></tr></thead>
              <tbody>
                @for (product of products(); track product.id) {
                  <tr>
                    <td><strong>{{ product.sku }}</strong></td>
                    <td>{{ product.name }}</td>
                    <td>{{ product.codigoBarras || '—' }}</td>
                    <td>{{ product.unit }}</td>
                    <td>{{ product.minimumStock }}</td>
                    <td>{{ product.active ? 'Ativo' : 'Inativo' }}</td>
                    <td class="row-actions">
                      <button class="button button-quiet" type="button" (click)="editProduct(product)">Editar</button>
                      <button class="button button-quiet" type="button" (click)="toggleProduct(product)">
                        {{ product.active ? 'Inativar' : 'Ativar' }}
                      </button>
                      <button class="button button-quiet" type="button" (click)="generateLabel(product)">
                        Gerar etiqueta
                      </button>
                    </td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        }
      </section>
      @if (labelProduct()) {
        <section class="print-label" aria-label="Prévia da etiqueta QR">
          <div>
            <strong>{{ labelProduct()?.name }}</strong>
            <span>{{ labelProduct()?.sku }}</span>
          </div>
          <img [src]="labelQrCode()" alt="QR Code com o SKU do produto" />
          <button class="button button-primary no-print" type="button" (click)="printLabel()">Imprimir etiqueta</button>
          <button class="button button-quiet no-print" type="button" (click)="labelProduct.set(null)">Fechar</button>
        </section>
      }
    }

    @if (tab() === 'warehouses') {
      <section class="card catalog-form">
        <h2>Novo depósito</h2>
        <form (ngSubmit)="saveWarehouse()">
          <div class="form-grid">
            <div class="field">
              <label for="warehouseCode">Código</label>
              <input id="warehouseCode" name="warehouseCode" [(ngModel)]="warehouseForm.code" required maxlength="64" />
            </div>
            <div class="field">
              <label for="warehouseName">Nome</label>
              <input id="warehouseName" name="warehouseName" [(ngModel)]="warehouseForm.name" required maxlength="160" />
            </div>
            <div class="field">
              <label for="warehouseLocation">Localização</label>
              <input id="warehouseLocation" name="warehouseLocation" [(ngModel)]="warehouseForm.location" required maxlength="240" />
            </div>
          </div>
          <div class="form-actions">
            <button class="button button-primary" type="submit" [disabled]="saving()">Cadastrar depósito</button>
          </div>
        </form>
      </section>
      <section class="card catalog-list">
        <h2>Depósitos</h2>
        @if (warehouses().length === 0) {
          <p class="empty-state">Nenhum depósito cadastrado.</p>
        } @else {
          <div class="table-wrap">
            <table>
              <thead><tr><th>Código</th><th>Nome</th><th>Localização</th></tr></thead>
              <tbody>
                @for (warehouse of warehouses(); track warehouse.id) {
                  <tr><td><strong>{{ warehouse.code }}</strong></td><td>{{ warehouse.name }}</td><td>{{ warehouse.location }}</td></tr>
                }
              </tbody>
            </table>
          </div>
        }
      </section>
    }

    @if (tab() === 'suppliers') {
      <section class="card catalog-form">
        <h2>Novo fornecedor</h2>
        <form (ngSubmit)="saveSupplier()">
          <div class="form-grid">
            <div class="field">
              <label for="supplierName">Nome</label>
              <input id="supplierName" name="supplierName" [(ngModel)]="supplierForm.name" required maxlength="160" />
            </div>
            <div class="field">
              <label for="supplierCnpj">CNPJ</label>
              <input id="supplierCnpj" name="supplierCnpj" [(ngModel)]="supplierForm.cnpj" required maxlength="18" placeholder="00.000.000/0000-00" />
              <small>Os dígitos verificadores são validados pela API.</small>
            </div>
          </div>
          <div class="form-actions">
            <button class="button button-primary" type="submit" [disabled]="saving()">Cadastrar fornecedor</button>
          </div>
        </form>
      </section>
      <section class="card catalog-list">
        <h2>Fornecedores</h2>
        @if (suppliers().length === 0) {
          <p class="empty-state">Nenhum fornecedor cadastrado.</p>
        } @else {
          <div class="table-wrap">
            <table>
              <thead><tr><th>Nome</th><th>CNPJ</th></tr></thead>
              <tbody>
                @for (supplier of suppliers(); track supplier.id) {
                  <tr><td>{{ supplier.name }}</td><td>{{ supplier.cnpj || 'Não informado (cadastro legado)' }}</td></tr>
                }
              </tbody>
            </table>
          </div>
        }
      </section>
    }
  `,
  styles: `
    .catalog-tabs { display: flex; gap: 0.5rem; margin-bottom: 1rem; }
    .catalog-tabs .button { background: #e7efea; color: #294136; }
    .catalog-tabs .button-primary { background: #176345; color: #fff; }
    .catalog-form, .catalog-list { margin-top: 1rem; }
    .catalog-form h2, .catalog-list h2 { font-size: 1.1rem; margin: 0 0 1rem; }
    .field-error { color: #982f20; }
    .field-valid { color: #176345; }
    .product-scan-actions { align-items: center; display: flex; gap: 0.4rem; }
    .product-scan-actions input { min-width: 0; }
    .row-actions { display: flex; gap: 0.25rem; }
    @media (max-width: 600px) { .catalog-tabs { flex-wrap: wrap; } }
  `,
})
export class CatalogPage implements OnInit {
  private readonly api = inject(InventoryApiService);

  readonly tab = signal<CatalogTab>('products');
  readonly products = signal<Product[]>([]);
  readonly warehouses = signal<Warehouse[]>([]);
  readonly suppliers = signal<Supplier[]>([]);
  readonly error = signal('');
  readonly success = signal('');
  readonly saving = signal(false);
  readonly editingProductId = signal<string | null>(null);
  readonly scannerOpen = signal(false);
  readonly labelProduct = signal<Product | null>(null);
  readonly labelQrCode = signal('');

  readonly units: { value: UnitOfMeasure; label: string }[] = [
    { value: 'UNIT', label: 'Unidade' },
    { value: 'BOX', label: 'Caixa' },
    { value: 'PACKAGE', label: 'Pacote' },
    { value: 'KILOGRAM', label: 'Quilograma (kg)' },
    { value: 'GRAM', label: 'Grama (g)' },
    { value: 'LITER', label: 'Litro (L)' },
    { value: 'MILLILITER', label: 'Mililitro (ml)' },
    { value: 'METER', label: 'Metro (m)' },
    { value: 'CENTIMETER', label: 'Centímetro (cm)' },
  ];

  productForm = {
    sku: '',
    codigoBarras: '',
    name: '',
    category: '',
    unit: 'UNIT' as UnitOfMeasure,
    minimumStock: '0',
  };
  warehouseForm = { code: '', name: '', location: '' };
  supplierForm = { name: '', cnpj: '' };

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    forkJoin({
      products: this.api.listProducts(),
      warehouses: this.api.listWarehouses(),
      suppliers: this.api.listSuppliers(),
    }).subscribe({
      next: (data) => {
        this.products.set(data.products);
        this.warehouses.set(data.warehouses);
        this.suppliers.set(data.suppliers);
        this.error.set('');
      },
      error: (error: unknown) => this.error.set(apiErrorMessage(error)),
    });
  }

  saveProduct(): void {
    this.performSave(
      this.editingProductId()
        ? this.api.updateProduct(this.editingProductId()!, {
            codigoBarras: this.productForm.codigoBarras.trim() || null,
            name: this.productForm.name.trim(),
            category: this.productForm.category.trim(),
            minimumStock: Number(this.productForm.minimumStock),
          })
        : this.api.registerProduct(this.productRequest()),
      this.editingProductId() ? 'Produto atualizado.' : 'Produto cadastrado.',
      () => this.resetProductForm(),
    );
  }

  editProduct(product: Product): void {
    this.editingProductId.set(product.id);
    this.productForm = {
      sku: product.sku,
      codigoBarras: product.codigoBarras ?? '',
      name: product.name,
      category: product.category,
      unit: product.unit,
      minimumStock: String(product.minimumStock),
    };
    this.tab.set('products');
    this.error.set('');
    this.success.set('');
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  toggleProduct(product: Product): void {
    this.performSave(
      this.api.setProductActive(product.id, !product.active),
      product.active ? 'Produto inativado.' : 'Produto ativado.',
    );
  }

  saveWarehouse(): void {
    this.performSave(
      this.api.registerWarehouse({
        code: this.warehouseForm.code.trim(),
        name: this.warehouseForm.name.trim(),
        location: this.warehouseForm.location.trim(),
      }),
      'Depósito cadastrado.',
      () => (this.warehouseForm = { code: '', name: '', location: '' }),
    );
  }

  saveSupplier(): void {
    this.performSave(
      this.api.registerSupplier({
        name: this.supplierForm.name.trim(),
        cnpj: this.supplierForm.cnpj.trim(),
      }),
      'Fornecedor cadastrado.',
      () => (this.supplierForm = { name: '', cnpj: '' }),
    );
  }

  resetProductForm(): void {
    this.editingProductId.set(null);
    this.productForm = {
      sku: '',
      codigoBarras: '',
      name: '',
      category: '',
      unit: 'UNIT',
      minimumStock: '0',
    };
  }

  barcodeValid(): boolean {
    const code = this.productForm.codigoBarras.trim();
    if (!/^\d+$/.test(code) || ![8, 12, 13].includes(code.length)) return false;
    const digits = [...code].map(Number);
    const checkDigit = digits.pop();
    const sum = digits.reduce((total, digit, index) => {
      const weight = (digits.length - index) % 2 === 1 ? 3 : 1;
      return total + digit * weight;
    }, 0);
    return checkDigit === (10 - (sum % 10)) % 10;
  }

  generateLabel(product: Product): void {
    this.error.set('');
    this.labelProduct.set(product);
    this.labelQrCode.set('');
    void QRCode.toDataURL(product.sku, { errorCorrectionLevel: 'M', margin: 1, width: 240 })
      .then((dataUrl) => this.labelQrCode.set(dataUrl))
      .catch(() => this.error.set('Não foi possível gerar a etiqueta QR deste produto.'));
  }

  printLabel(): void {
    window.print();
  }

  private productRequest(): RegisterProductRequest {
    return {
      sku: this.productForm.sku.trim(),
      codigoBarras: this.productForm.codigoBarras.trim() || null,
      name: this.productForm.name.trim(),
      category: this.productForm.category.trim(),
      unit: this.productForm.unit,
      minimumStock: Number(this.productForm.minimumStock),
    };
  }

  private performSave<T>(request: Observable<T>, success: string, reset?: () => void): void {
    this.error.set('');
    this.success.set('');
    this.saving.set(true);
    request.subscribe({
      next: () => {
        this.saving.set(false);
        this.success.set(success);
        reset?.();
        this.load();
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.error.set(apiErrorMessage(error));
      },
    });
  }
}
