import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { of } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { LoginPage } from './login.page';

describe('LoginPage test access shortcuts', () => {
  let auth: jasmine.SpyObj<AuthService>;
  let router: jasmine.SpyObj<Router>;

  beforeEach(async () => {
    auth = jasmine.createSpyObj<AuthService>('AuthService', ['login']);
    auth.login.and.returnValue(of(undefined));
    router = jasmine.createSpyObj<Router>('Router', ['navigateByUrl']);
    await TestBed.configureTestingModule({
      imports: [LoginPage],
      providers: [
        { provide: AuthService, useValue: auth },
        { provide: Router, useValue: router },
      ],
    }).compileComponents();
  });

  it('authenticates with the test administrator account', () => {
    const fixture = TestBed.createComponent(LoginPage);
    fixture.detectChanges();

    fixture.nativeElement.querySelector('button').click();

    expect(auth.login).toHaveBeenCalledWith('admin', 'admin123');
    expect(router.navigateByUrl).toHaveBeenCalledWith('/products');
  });

  it('authenticates with the test operator account', () => {
    const fixture = TestBed.createComponent(LoginPage);
    fixture.detectChanges();

    const buttons = fixture.nativeElement.querySelectorAll('button');
    buttons[1].click();

    expect(auth.login).toHaveBeenCalledWith('operador', 'operador123');
    expect(router.navigateByUrl).toHaveBeenCalledWith('/products');
  });
});
