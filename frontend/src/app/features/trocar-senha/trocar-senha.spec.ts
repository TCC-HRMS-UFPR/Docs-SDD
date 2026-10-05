import { TestBed } from '@angular/core/testing';

import { AuthService } from '../../core/services/auth.service';
import { TrocarSenhaComponent } from './trocar-senha';

describe('TrocarSenhaComponent', () => {
  const authService = {
    updatePassword: vi.fn().mockResolvedValue(undefined),
    abrirCentralDaConta: vi.fn(),
  };

  beforeEach(async () => {
    authService.updatePassword.mockClear();
    authService.abrirCentralDaConta.mockClear();
    await TestBed.configureTestingModule({
      imports: [TrocarSenhaComponent],
      providers: [{ provide: AuthService, useValue: authService }],
    }).compileComponents();
  });

  it('delegates password changes to Keycloak', async () => {
    const component = TestBed.createComponent(TrocarSenhaComponent).componentInstance;
    await component.alterarSenha();

    expect(authService.updatePassword).toHaveBeenCalledOnce();
  });

  it('delegates security methods to the Keycloak account console', () => {
    const component = TestBed.createComponent(TrocarSenhaComponent).componentInstance;
    component.abrirCentralDaConta();

    expect(authService.abrirCentralDaConta).toHaveBeenCalledOnce();
  });
});
