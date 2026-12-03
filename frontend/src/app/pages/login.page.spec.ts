import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { of } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { InventoryApiService } from '../core/inventory-api.service';
import { LoginPage } from './login.page';

describe('LoginPage test access shortcuts', () => {
  let auth: jasmine.SpyObj<AuthService>;
  let router: jasmine.SpyObj<Router>;
  let api: jasmine.SpyObj<InventoryApiService>;

  beforeEach(async () => {
    auth = jasmine.createSpyObj<AuthService>('AuthService', ['login']);
    auth.login.and.returnValue(of(undefined));
    router = jasmine.createSpyObj<Router>('Router', ['navigateByUrl']);
    api = jasmine.createSpyObj<InventoryApiService>('InventoryApiService', ['testLoginCredentials']);
    api.testLoginCredentials.and.returnValue(of({
      admin: { username: 'test-admin', password: 'admin-from-env' },
      operator: { username: 'test-operator', password: 'operator-from-env' },
    }));
    await TestBed.configureTestingModule({
      imports: [LoginPage],
      providers: [
        { provide: AuthService, useValue: auth },
        { provide: Router, useValue: router },
        { provide: InventoryApiService, useValue: api },
      ],
    }).compileComponents();
  });

  it('authenticates with the test administrator account', () => {
    const fixture = TestBed.createComponent(LoginPage);
    fixture.detectChanges();

    fixture.nativeElement.querySelector('button').click();

    expect(auth.login).toHaveBeenCalledWith('test-admin', 'admin-from-env');
    expect(router.navigateByUrl).toHaveBeenCalledWith('/products');
  });

  it('authenticates with the test operator account', () => {
    const fixture = TestBed.createComponent(LoginPage);
    fixture.detectChanges();

    const buttons = fixture.nativeElement.querySelectorAll('button');
    buttons[1].click();

    expect(auth.login).toHaveBeenCalledWith('test-operator', 'operator-from-env');
    expect(router.navigateByUrl).toHaveBeenCalledWith('/products');
  });
});
