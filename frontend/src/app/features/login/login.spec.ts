import { ComponentFixture, TestBed } from '@angular/core/testing';

import { AuthService } from '../../core/services/auth.service';
import { LoginComponent } from './login';

describe('LoginComponent', () => {
  let component: LoginComponent;
  const authService = { login: vi.fn().mockResolvedValue(undefined) };

  beforeEach(async () => {
    authService.login.mockClear();
    await TestBed.configureTestingModule({
      imports: [LoginComponent],
      providers: [{ provide: AuthService, useValue: authService }],
    }).compileComponents();

    component = TestBed.createComponent(LoginComponent).componentInstance;
  });

  it('delegates login to the OIDC provider without collecting credentials', async () => {
    await component.fazerLogin();

    expect(authService.login).toHaveBeenCalledOnce();
  });
});
