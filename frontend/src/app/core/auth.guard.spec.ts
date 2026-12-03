import { TestBed } from '@angular/core/testing';
import {
  ActivatedRouteSnapshot,
  provideRouter,
  Router,
  RouterStateSnapshot,
  UrlTree,
} from '@angular/router';
import { AuthService } from './auth.service';
import { roleGuard } from './auth.guard';

describe('roleGuard', () => {
  let auth: jasmine.SpyObj<AuthService>;

  beforeEach(() => {
    auth = jasmine.createSpyObj<AuthService>('AuthService', ['hasAnyRole']);
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: auth },
      ],
    });
  });

  it('allows an ADMIN into admin-only routes', () => {
    auth.hasAnyRole.and.returnValue(true);
    const route = new ActivatedRouteSnapshot();
    Object.defineProperty(route, 'data', { value: { roles: ['ADMIN'] } });

    const result = TestBed.runInInjectionContext(() =>
      roleGuard(route, {} as RouterStateSnapshot),
    );

    expect(result).toBeTrue();
  });

  it('redirects an OPERADOR away from admin-only routes', () => {
    auth.hasAnyRole.and.returnValue(false);
    const route = new ActivatedRouteSnapshot();
    Object.defineProperty(route, 'data', { value: { roles: ['ADMIN'] } });

    const result = TestBed.runInInjectionContext(() =>
      roleGuard(route, {} as RouterStateSnapshot),
    );

    expect(result instanceof UrlTree).toBeTrue();
    expect(TestBed.inject(Router).serializeUrl(result as UrlTree)).toBe('/products');
  });
});
