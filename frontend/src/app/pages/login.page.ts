import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { apiErrorMessage } from '../core/api-error';
import { AuthService } from '../core/auth.service';
import { TestLoginCredentials } from '../core/api.models';
import { InventoryApiService } from '../core/inventory-api.service';

@Component({
  standalone: true,
  selector: 'app-login-page',
  imports: [FormsModule],
  template: `
    <section class="login-layout">
      <div class="login-intro">
        <p class="eyebrow">CONTROLE SIMPLES, ESTOQUE CONFIÁVEL</p>
        <h1>Gestão de estoque sem perder o fio da operação.</h1>
        <p>Acesse produtos, movimentações e alertas de reposição em um só lugar.</p>
      </div>
      <form class="card login-card" (ngSubmit)="submit()">
        <h2>Entrar</h2>
        <p class="muted">Use suas credenciais de acesso.</p>
        @if (testCredentials()) {
          <div class="test-logins" aria-label="Acessos de teste">
            <span>Acesso rápido de desenvolvimento</span>
            <button
              class="button button-quiet"
              type="button"
              [disabled]="loading"
              (click)="loginAs('ADMIN')"
            >
              Entrar como ADMIN
            </button>
            <button
              class="button button-quiet"
              type="button"
              [disabled]="loading"
              (click)="loginAs('OPERADOR')"
            >
              Entrar como OPERADOR
            </button>
          </div>
        }
        @if (error) {
          <div class="notice notice-error" role="alert">{{ error }}</div>
        }
        <div class="field">
          <label for="username">Usuário</label>
          <input
            id="username"
            name="username"
            [(ngModel)]="username"
            autocomplete="username"
            required
          />
        </div>
        <div class="field">
          <label for="password">Senha</label>
          <input
            id="password"
            name="password"
            [(ngModel)]="password"
            type="password"
            autocomplete="current-password"
            required
          />
        </div>
        <button class="button button-primary login-submit" type="submit" [disabled]="loading">
          {{ loading ? 'Autenticando…' : 'Entrar' }}
        </button>
      </form>
    </section>
  `,
  styles: `
    .login-layout {
      align-items: center;
      display: grid;
      gap: 4rem;
      grid-template-columns: minmax(0, 1fr) minmax(300px, 420px);
      min-height: 65vh;
    }

    .login-intro {
      max-width: 600px;
    }

    .eyebrow {
      color: #26734f;
      font-size: 0.78rem;
      font-weight: 800;
      letter-spacing: 0.12em;
    }

    .login-intro h1 {
      color: #173c2c;
      font-size: clamp(2.2rem, 5vw, 4rem);
      letter-spacing: -0.06em;
      line-height: 1.08;
      margin: 1rem 0;
    }

    .login-intro > p:last-child {
      color: #66776e;
      font-size: 1.1rem;
      line-height: 1.6;
      max-width: 480px;
    }

    .login-card h2 {
      margin: 0 0 0.4rem;
    }

    .login-card .field {
      margin-top: 1.1rem;
    }

    .test-logins {
      display: grid;
      gap: 0.55rem;
      margin-top: 1rem;
    }

    .test-logins > span {
      color: #66776e;
      font-size: 0.85rem;
      font-weight: 700;
    }

    .login-submit {
      margin-top: 1.35rem;
      width: 100%;
    }

    @media (max-width: 760px) {
      .login-layout {
        grid-template-columns: 1fr;
        gap: 2rem;
        padding: 1rem 0;
      }
    }
  `,
})
export class LoginPage implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly api = inject(InventoryApiService);

  readonly testCredentials = signal<TestLoginCredentials | null>(null);
  username = '';
  password = '';
  error = '';
  loading = false;

  ngOnInit(): void {
    this.api.testLoginCredentials().subscribe({
      next: (credentials) => this.testCredentials.set(credentials),
      error: () => this.testCredentials.set(null),
    });
  }

  submit(): void {
    this.authenticate(this.username, this.password);
  }

  loginAs(role: 'ADMIN' | 'OPERADOR'): void {
    const credentials = role === 'ADMIN'
      ? this.testCredentials()?.admin
      : this.testCredentials()?.operator;
    if (!credentials) return;
    this.authenticate(credentials.username, credentials.password);
  }

  private authenticate(username: string, password: string): void {
    this.error = '';
    this.loading = true;
    this.auth.login(username, password).subscribe({
      next: () => {
        this.loading = false;
        void this.router.navigateByUrl('/products');
      },
      error: (error: unknown) => {
        this.loading = false;
        this.error = apiErrorMessage(error);
      },
    });
  }
}
