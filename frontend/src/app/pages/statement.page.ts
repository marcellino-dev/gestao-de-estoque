import { Component, inject, OnInit, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { apiErrorMessage } from '../core/api-error';
import { MovementFilters, MovementType, PageResponse, StockMovement } from '../core/api.models';
import { InventoryApiService } from '../core/inventory-api.service';

@Component({
  standalone: true,
  selector: 'app-statement-page',
  imports: [DatePipe, FormsModule],
  template: `
    <section class="page-heading">
      <div>
        <h1>Extrato</h1>
        <p>Histórico de movimentações com filtros e paginação.</p>
      </div>
    </section>

    @if (error()) {
      <div class="notice notice-error" role="alert">{{ error() }}</div>
    }

    <form class="card filters" (ngSubmit)="search()">
      <div class="form-grid">
        <div class="field">
          <label for="sku">SKU</label>
          <input id="sku" name="sku" [(ngModel)]="filters.sku" />
        </div>
        <div class="field">
          <label for="warehouseId">Depósito (UUID)</label>
          <input id="warehouseId" name="warehouseId" [(ngModel)]="filters.warehouseId" />
        </div>
        <div class="field">
          <label for="type">Tipo</label>
          <select id="type" name="type" [(ngModel)]="filters.type">
            <option value="">Todos</option>
            <option value="ENTRY">Entrada</option>
            <option value="EXIT">Saída</option>
            <option value="ADJUSTMENT">Ajuste</option>
            <option value="TRANSFER">Transferência</option>
          </select>
        </div>
        <div class="field">
          <label for="from">De</label>
          <input id="from" name="from" type="datetime-local" [(ngModel)]="filters.from" />
        </div>
        <div class="field">
          <label for="to">Até</label>
          <input id="to" name="to" type="datetime-local" [(ngModel)]="filters.to" />
        </div>
      </div>
      <div class="form-actions">
        <button class="button button-primary" type="submit">Aplicar filtros</button>
      </div>
    </form>

    <section class="card results">
      @if (loading()) {
        <p class="empty-state">Carregando extrato…</p>
      } @else if (page().content.length === 0) {
        <p class="empty-state">Nenhuma movimentação encontrada.</p>
      } @else {
        <div class="table-wrap">
          <table>
            <thead>
              <tr><th>Data</th><th>Tipo</th><th>SKU</th><th>Quantidade</th><th>Depósito</th><th>Responsável</th><th>Motivo</th></tr>
            </thead>
            <tbody>
              @for (movement of page().content; track movement.id) {
                <tr>
                  <td>{{ movement.occurredAt | date: 'short' }}</td>
                  <td>{{ movement.type }}</td>
                  <td><strong>{{ movement.sku }}</strong></td>
                  <td>{{ movement.quantity }}</td>
                  <td>{{ movement.sourceWarehouseId }}</td>
                  <td>{{ movement.responsible }}</td>
                  <td>{{ movement.reason }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
      <div class="pagination">
        <button class="button button-quiet" type="button" (click)="previous()" [disabled]="page().page <= 0">
          Anterior
        </button>
        <span>Página {{ page().page + 1 }} de {{ page().totalPages || 1 }} · {{ page().totalElements }} registros</span>
        <button
          class="button button-quiet"
          type="button"
          (click)="next()"
          [disabled]="page().page + 1 >= page().totalPages"
        >
          Próxima
        </button>
      </div>
    </section>
  `,
})
export class StatementPage implements OnInit {
  private readonly api = inject(InventoryApiService);

  readonly loading = signal(false);
  readonly error = signal('');
  readonly page = signal<PageResponse<StockMovement>>({
    content: [],
    page: 0,
    size: 20,
    totalElements: 0,
    totalPages: 0,
  });

  filters = {
    sku: '',
    warehouseId: '',
    type: '' as MovementType | '',
    from: '',
    to: '',
  };

  ngOnInit(): void {
    this.search();
  }

  search(): void {
    this.loading.set(true);
    this.error.set('');
    const filters: MovementFilters = {
      page: 0,
      size: 20,
      ...(this.filters.sku.trim() ? { sku: this.filters.sku.trim() } : {}),
      ...(this.filters.warehouseId.trim()
        ? { warehouseId: this.filters.warehouseId.trim() }
        : {}),
      ...(this.filters.type ? { type: this.filters.type } : {}),
      ...(this.filters.from ? { occurredFrom: new Date(this.filters.from).toISOString() } : {}),
      ...(this.filters.to ? { occurredTo: new Date(this.filters.to).toISOString() } : {}),
    };
    this.fetchPage(filters);
  }

  previous(): void {
    this.changePage(this.page().page - 1);
  }

  next(): void {
    this.changePage(this.page().page + 1);
  }

  private changePage(pageNumber: number): void {
    if (pageNumber < 0 || pageNumber >= this.page().totalPages) {
      return;
    }
    this.fetchPage({ ...this.currentFilters, page: pageNumber });
  }

  private currentFilters: MovementFilters = { page: 0, size: 20 };

  private fetchPage(filters: MovementFilters): void {
    this.currentFilters = filters;
    this.loading.set(true);
    this.api.statement(filters).subscribe({
      next: (page) => {
        this.page.set(page);
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.error.set(apiErrorMessage(error));
        this.loading.set(false);
      },
    });
  }
}
