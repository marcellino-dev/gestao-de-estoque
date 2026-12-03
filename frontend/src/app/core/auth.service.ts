import { HttpClient } from '@angular/common/http';
import { computed, Injectable, signal } from '@angular/core';
import { map, Observable, tap } from 'rxjs';
import { LoginResponse } from './api.models';
import { API_BASE } from './api-base';

interface JwtClaims {
  sub?: string;
  exp?: number;
  roles?: string[];
}

const TOKEN_KEY = 'estoque.accessToken';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly accessToken = signal(this.readStoredToken());
  private readonly claims = computed(() => this.decode(this.accessToken()));

  readonly username = computed(() => this.claims()?.sub ?? '');
  readonly roles = computed(() => this.claims()?.roles ?? []);

  constructor(private readonly http: HttpClient) {}

  login(username: string, password: string): Observable<void> {
    return this.http
      .post<LoginResponse>(`${API_BASE}/auth/login`, { username, password })
      .pipe(
        tap((response) => this.storeToken(response.accessToken)),
        map(() => undefined),
      );
  }

  logout(): void {
    this.storeToken(null);
  }

  token(): string | null {
    return this.accessToken();
  }

  isAuthenticated(): boolean {
    const claims = this.claims();
    if (!claims?.exp || claims.exp * 1000 <= Date.now()) {
      if (this.accessToken()) {
        this.logout();
      }
      return false;
    }
    return true;
  }

  hasAnyRole(roles: readonly string[]): boolean {
    return this.isAuthenticated() && roles.some((role) => this.roles().includes(role));
  }

  private storeToken(token: string | null): void {
    this.accessToken.set(token);
    if (typeof sessionStorage !== 'undefined') {
      if (token) {
        sessionStorage.setItem(TOKEN_KEY, token);
      } else {
        sessionStorage.removeItem(TOKEN_KEY);
      }
    }
  }

  private readStoredToken(): string | null {
    return typeof sessionStorage === 'undefined' ? null : sessionStorage.getItem(TOKEN_KEY);
  }

  private decode(token: string | null): JwtClaims | null {
    if (!token) {
      return null;
    }
    try {
      const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
      const decoded = atob(payload);
      const bytes = Uint8Array.from(decoded, (character) => character.charCodeAt(0));
      return JSON.parse(new TextDecoder().decode(bytes)) as JwtClaims;
    } catch {
      return null;
    }
  }
}
