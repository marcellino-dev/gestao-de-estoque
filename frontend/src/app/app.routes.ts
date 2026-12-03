import { Routes } from '@angular/router';
import { authenticatedGuard, roleGuard } from './core/auth.guard';

export const routes: Routes = [
  {
    path: 'login',
    loadComponent: () => import('./pages/login.page').then((module) => module.LoginPage),
  },
  {
    path: 'products',
    canActivate: [authenticatedGuard],
    loadComponent: () => import('./pages/products.page').then((module) => module.ProductsPage),
  },
  {
    path: 'stock-lookup',
    canActivate: [authenticatedGuard],
    loadComponent: () =>
      import('./pages/stock-lookup.page').then((module) => module.StockLookupPage),
  },
  {
    path: 'catalog',
    canActivate: [authenticatedGuard, roleGuard],
    data: { roles: ['ADMIN'] },
    loadComponent: () => import('./pages/catalog.page').then((module) => module.CatalogPage),
  },
  {
    path: 'movements',
    canActivate: [authenticatedGuard, roleGuard],
    data: { roles: ['ADMIN', 'OPERADOR'] },
    loadComponent: () => import('./pages/movement.page').then((module) => module.MovementPage),
  },
  {
    path: 'statement',
    canActivate: [authenticatedGuard],
    loadComponent: () => import('./pages/statement.page').then((module) => module.StatementPage),
  },
  {
    path: 'replenishment',
    canActivate: [authenticatedGuard],
    loadComponent: () =>
      import('./pages/replenishment.page').then((module) => module.ReplenishmentPage),
  },
  { path: '', pathMatch: 'full', redirectTo: 'products' },
  { path: '**', redirectTo: 'products' },
];
