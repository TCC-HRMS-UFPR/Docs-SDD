import { TestBed } from '@angular/core/testing';

import { AuthService } from '../../core/services/auth.service';
import { TrocarSenhaComponent } from './trocar-senha';

describe('TrocarSenhaComponent', () => {
  const authService = { updatePassword: vi.fn().mockResolvedValue(undefined) };

  beforeEach(async () => {
    authService.updatePassword.mockClear();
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
});
