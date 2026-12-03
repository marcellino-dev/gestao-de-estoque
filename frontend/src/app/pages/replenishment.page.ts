import { Component, inject, OnInit, signal } from '@angular/core';
import { apiErrorMessage } from '../core/api-error';
import { ReplenishmentProduct } from '../core/api.models';
import { InventoryApiService } from '../core/inventory-api.service';

@Component({
  standalone: true,
  selector: 'app-replenishment-page',
  template: `
    <section class="page-heading">
      <div>
        <h1>Reposição</h1>
        <p>Produtos cujo saldo total está abaixo do estoque mínimo.</p>
      </div>
      <button class="button button-primary" type="button" (click)="load()">Atualizar</button>
    </section>
    @if (error()) {
      <div class="notice notice-error" role="alert">{{ error() }}</div>
    }
    <section class="card">
      @if (loading()) {
        <p class="empty-state">Consultando níveis de estoque…</p>
      } @else if (products().length === 0) {
        <p class="empty-state">Nenhum produto precisa de reposição.</p>
      } @else {
        <div class="table-wrap">
          <table>
            <thead>
              <tr><th>SKU</th><th>Produto</th><th>Categoria</th><th>Saldo atual</th><th>Estoque mínimo</th><th>Faltante</th></tr>
            </thead>
            <tbody>
              @for (product of products(); track product.id) {
                <tr>
                  <td><strong>{{ product.sku }}</strong></td>
                  <td>{{ product.name }}</td>
                  <td>{{ product.category }}</td>
                  <td>{{ product.currentStock }} {{ product.unit }}</td>
                  <td>{{ product.minimumStock }} {{ product.unit }}</td>
                  <td><span class="badge badge-warning">{{ product.shortage }} {{ product.unit }}</span></td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
    </section>
  `,
})
export class ReplenishmentPage implements OnInit {
  private readonly api = inject(InventoryApiService);

  readonly products = signal<ReplenishmentProduct[]>([]);
  readonly loading = signal(false);
  readonly error = signal('');

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set('');
    this.api.listReplenishmentProducts().subscribe({
      next: (products) => {
        this.products.set(products);
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.error.set(apiErrorMessage(error));
        this.loading.set(false);
      },
    });
  }
}
