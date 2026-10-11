import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { AuthService } from '../../core/services/auth.service';
import { IdentidadeApiService } from '../../core/services/identidade-api.service';
import { TrocarSenhaComponent } from './trocar-senha';

describe('Segurança da conta', () => {
  const auth = {
    updatePassword: vi.fn().mockResolvedValue(undefined),
    configurarTotp: vi.fn().mockResolvedValue(undefined),
    cadastrarPasskey: vi.fn().mockResolvedValue(undefined),
    removerCredencial: vi.fn().mockResolvedValue(undefined),
  };
  const api = { credenciais: vi.fn() };
  beforeEach(async () => {
    vi.clearAllMocks();
    api.credenciais.mockReturnValue(
      of([{ id: 'otp-id', type: 'otp', userLabel: 'Meu autenticador', createdDate: null }]),
    );
    await TestBed.configureTestingModule({
      imports: [TrocarSenhaComponent],
      providers: [
        { provide: AuthService, useValue: auth },
        { provide: IdentidadeApiService, useValue: api },
      ],
    }).compileComponents();
  });
  it('lists configured methods and delegates removal to fresh authentication', async () => {
    const fixture = TestBed.createComponent(TrocarSenhaComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    expect(fixture.nativeElement.textContent).toContain('Meu autenticador');
    await fixture.componentInstance.remover(fixture.componentInstance.credenciais()[0]);
    expect(auth.removerCredencial).toHaveBeenCalledWith('otp-id');
  });
  it('does not present a failed request as an account without methods', async () => {
    api.credenciais.mockReturnValue(throwError(() => ({ status: 503 })));
    const fixture = TestBed.createComponent(TrocarSenhaComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    expect(fixture.nativeElement.textContent).toContain('Não foi possível consultar');
    expect(fixture.nativeElement.textContent).not.toContain('Você ainda não cadastrou');
  });
  it('delegates password and registration operations to official actions', async () => {
    for (const [method, spy] of [
      ['alterarSenha', auth.updatePassword],
      ['configurarTotp', auth.configurarTotp],
      ['cadastrarPasskey', auth.cadastrarPasskey],
    ] as const) {
      const component = TestBed.createComponent(TrocarSenhaComponent).componentInstance;
      await component[method]();
      expect(spy).toHaveBeenCalledOnce();
    }
  });
});
