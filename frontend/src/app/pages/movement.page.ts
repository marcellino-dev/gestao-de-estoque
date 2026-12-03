import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { apiErrorMessage } from '../core/api-error';
import { AdjustmentDirection } from '../core/api.models';
import {
  AdjustmentRequest,
  EntryRequest,
  ExitRequest,
  InventoryApiService,
  TransferRequest,
} from '../core/inventory-api.service';
import { AuthService } from '../core/auth.service';

type MovementMode = 'ENTRY' | 'EXIT' | 'ADJUSTMENT' | 'TRANSFER';

@Component({
  standalone: true,
  selector: 'app-movement-page',
  imports: [FormsModule],
  template: `
    <section class="page-heading">
      <div>
        <h1>Registrar movimentação</h1>
        <p>Registre cada alteração de estoque com responsável e justificativa.</p>
      </div>
    </section>

    @if (error) {
      <div class="notice notice-error" role="alert">{{ error }}</div>
    }
    @if (success) {
      <div class="notice notice-success" role="status">{{ success }}</div>
    }

    <form class="card" (ngSubmit)="submit()">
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
          <label for="sku">SKU</label>
          <input id="sku" name="sku" [(ngModel)]="form.sku" required maxlength="64" />
        </div>

        @if (mode === 'TRANSFER') {
          <div class="field">
            <label for="sourceWarehouseId">Depósito de origem (UUID)</label>
            <input id="sourceWarehouseId" name="sourceWarehouseId" [(ngModel)]="form.warehouseId" required />
          </div>
          <div class="field">
            <label for="destinationWarehouseId">Depósito de destino (UUID)</label>
            <input id="destinationWarehouseId" name="destinationWarehouseId" [(ngModel)]="form.destinationWarehouseId" required />
          </div>
        } @else {
          <div class="field">
            <label for="warehouseId">Depósito (UUID)</label>
            <input id="warehouseId" name="warehouseId" [(ngModel)]="form.warehouseId" required />
          </div>
        }

        <div class="field">
          <label for="quantity">Quantidade</label>
          <input
            id="quantity"
            name="quantity"
            type="number"
            min="0.0001"
            step="any"
            [(ngModel)]="form.quantity"
            required
          />
        </div>

        @if (mode === 'ENTRY' || (mode === 'ADJUSTMENT' && direction === 'INCREASE')) {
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
            />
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
          <input id="responsible" name="responsible" [(ngModel)]="form.responsible" required maxlength="160" />
        </div>
        <div class="field">
          <label for="reason">Motivo</label>
          <input id="reason" name="reason" [(ngModel)]="form.reason" required maxlength="500" />
        </div>
      </div>
      <div class="form-actions">
        <button class="button button-primary" type="submit" [disabled]="loading">
          {{ loading ? 'Registrando…' : 'Registrar' }}
        </button>
      </div>
    </form>
  `,
})
export class MovementPage {
  private readonly api = inject(InventoryApiService);
  private readonly auth = inject(AuthService);

  mode: MovementMode = 'ENTRY';
  direction: AdjustmentDirection = 'INCREASE';
  loading = false;
  error = '';
  success = '';
  form = {
    sku: '',
    warehouseId: '',
    destinationWarehouseId: '',
    quantity: '',
    unitCost: '',
    responsible: this.auth.username(),
    reason: '',
  };

  isAdmin(): boolean {
    return this.auth.hasAnyRole(['ADMIN']);
  }

  submit(): void {
    this.error = '';
    this.success = '';
    this.loading = true;
    const common = {
      sku: this.form.sku.trim(),
      quantity: Number(this.form.quantity),
      responsible: this.form.responsible.trim(),
      reason: this.form.reason.trim(),
    };

    const request = this.sendMovement(common);
    request.subscribe({
      next: (movement) => {
        this.success = `Movimentação ${movement.id} registrada.`;
        this.loading = false;
        this.form.quantity = '';
        this.form.unitCost = '';
        this.form.reason = '';
      },
      error: (error: unknown) => {
        this.error = apiErrorMessage(error);
        this.loading = false;
      },
    });
  }

  private sendMovement(common: Pick<EntryRequest, 'sku' | 'quantity' | 'responsible' | 'reason'>) {
    switch (this.mode) {
      case 'ENTRY': {
        const request: EntryRequest = {
          ...common,
          warehouseId: this.form.warehouseId.trim(),
          unitCost: Number(this.form.unitCost),
        };
        return this.api.registerEntry(request);
      }
      case 'EXIT': {
        const request: ExitRequest = {
          ...common,
          warehouseId: this.form.warehouseId.trim(),
        };
        return this.api.registerExit(request);
      }
      case 'ADJUSTMENT': {
        const request: AdjustmentRequest = {
          ...common,
          warehouseId: this.form.warehouseId.trim(),
          direction: this.direction,
          ...(this.direction === 'INCREASE' ? { unitCost: Number(this.form.unitCost) } : {}),
        };
        return this.api.registerAdjustment(request);
      }
      case 'TRANSFER': {
        const request: TransferRequest = {
          ...common,
          sourceWarehouseId: this.form.warehouseId.trim(),
          destinationWarehouseId: this.form.destinationWarehouseId.trim(),
        };
        return this.api.transfer(request);
      }
      default:
        throw new Error('Tipo de movimentação não suportado');
    }
  }
}
