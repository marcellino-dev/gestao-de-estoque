import { Component, inject, OnInit, signal } from '@angular/core';
import { forkJoin } from 'rxjs';
import { apiErrorMessage } from '../core/api-error';
import { Product } from '../core/api.models';
import { InventoryApiService } from '../core/inventory-api.service';

@Component({
  standalone: true,
  selector: 'app-products-page',
  template: `
    <section class="page-heading">
      <div>
        <h1>Produtos</h1>
        <p>Visão geral dos itens cadastrados e dos níveis de estoque.</p>
      </div>
      <button class="button button-primary" type="button" (click)="load()">Atualizar</button>
    </section>

    @if (error()) {
      <div class="notice notice-error" role="alert">{{ error() }}</div>
    }

    <section class="card">
      @if (loading()) {
        <p class="empty-state">Carregando produtos…</p>
      } @else if (products().length === 0) {
        <p class="empty-state">Nenhum produto cadastrado.</p>
      } @else {
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>SKU</th>
                <th>Produto</th>
                <th>Categoria</th>
                <th>Unidade</th>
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
                  <td>{{ product.minimumStock }}</td>
                  <td>
                    @if (belowMinimum().has(product.id)) {
                      <span class="badge badge-warning">Estoque baixo</span>
                    } @else if (product.active) {
                      <span class="badge badge-neutral">Ativo</span>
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

  readonly products = signal<Product[]>([]);
  readonly belowMinimum = signal(new Set<string>());
  readonly loading = signal(false);
  readonly error = signal('');

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set('');
    forkJoin({
      products: this.api.listProducts(),
      replenishment: this.api.listReplenishmentProducts(),
    }).subscribe({
      next: ({ products, replenishment }) => {
        this.products.set(products);
        this.belowMinimum.set(new Set(replenishment.map((product) => product.id)));
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.error.set(apiErrorMessage(error));
        this.loading.set(false);
      },
    });
  }
}
