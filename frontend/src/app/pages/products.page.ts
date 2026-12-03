import { Component, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { apiErrorMessage } from '../core/api-error';
import { Product, StockBalance } from '../core/api.models';
import { AuthService } from '../core/auth.service';
import { InventoryApiService } from '../core/inventory-api.service';

@Component({
  standalone: true,
  selector: 'app-products-page',
  imports: [RouterLink],
  template: `
    <section class="page-heading">
      <div>
        <h1>Produtos</h1>
        <p>Visão geral dos itens cadastrados e dos níveis de estoque.</p>
      </div>
      <div class="toolbar">
        @if (isAdmin()) {
          <a class="button button-primary" routerLink="/catalog">Novo produto</a>
        }
        <button class="button button-quiet" type="button" (click)="load()">Atualizar</button>
      </div>
    </section>

    @if (error()) {
      <div class="notice notice-error" role="alert">{{ error() }}</div>
    }

    <section class="card">
      @if (loading()) {
        <p class="empty-state">Carregando produtos…</p>
      } @else if (products().length === 0) {
        <div class="empty-state">
          <p>Nenhum produto cadastrado.</p>
          @if (isAdmin()) {
            <a class="button button-primary" routerLink="/catalog">Cadastrar primeiro produto</a>
          }
        </div>
      } @else {
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>SKU</th>
                <th>Produto</th>
                <th>Categoria</th>
                <th>Unidade</th>
                <th>Saldo total</th>
                <th>Estoque mínimo</th>
                <th>Situação</th>
              </tr>
            </thead>
            <tbody>
              @for (product of products(); track product.id) {
                <tr>
                  <td><strong>{{ product.sku }}</strong></td>
                  <td>{{ product.name }}</td>
                  <td>{{ product.category }}</td>
                  <td>{{ product.unit }}</td>
                  <td>{{ stockBySku().get(product.sku) ?? 0 }}</td>
                  <td>{{ product.minimumStock }}</td>
                  <td>
                    @if (belowMinimum().has(product.id)) {
                      <span class="badge badge-warning">Estoque baixo</span>
                    } @else if (product.active) {
                      <span class="badge badge-neutral">Regular</span>
                    } @else {
                      <span class="badge badge-neutral">Inativo</span>
                    }
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
    </section>
  `,
})
export class ProductsPage implements OnInit {
  private readonly api = inject(InventoryApiService);
  private readonly auth = inject(AuthService);

  readonly products = signal<Product[]>([]);
  readonly belowMinimum = signal(new Set<string>());
  readonly stockBySku = signal(new Map<string, number>());
  readonly loading = signal(false);
  readonly error = signal('');

  ngOnInit(): void {
    this.load();
  }

  isAdmin(): boolean {
    return this.auth.hasAnyRole(['ADMIN']);
  }

  load(): void {
    this.loading.set(true);
    this.error.set('');
    forkJoin({
      products: this.api.listProducts(),
      replenishment: this.api.listReplenishmentProducts(),
      balances: this.api.listStockBalances(),
    }).subscribe({
      next: ({ products, replenishment, balances }) => {
        this.products.set(products);
        this.belowMinimum.set(new Set(replenishment.map((product) => product.id)));
        this.stockBySku.set(this.totalStockBySku(balances));
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.error.set(apiErrorMessage(error));
        this.loading.set(false);
      },
    });
  }

  private totalStockBySku(balances: StockBalance[]): Map<string, number> {
    return balances.reduce((totals, balance) => {
      totals.set(balance.sku, (totals.get(balance.sku) ?? 0) + balance.quantity);
      return totals;
    }, new Map<string, number>());
  }
}
