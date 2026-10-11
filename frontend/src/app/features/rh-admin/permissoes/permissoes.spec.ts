import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { ColaboradoresApiService } from '../../../core/services/colaboradores-api.service';
import { IdentidadeApiService } from '../../../core/services/identidade-api.service';
import { PermissoesComponent } from './permissoes';

describe('Permissões', () => {
  const dados = {
    colaboradorId: 7,
    perfisDiretos: ['FUNCIONARIO'],
    perfisEfetivos: ['FUNCIONARIO'],
    perfisAdministraveis: ['GESTOR', 'FUNCIONARIO_RH'],
    podeAlterar: true,
  };
  const api = { perfis: vi.fn(), alterarPerfil: vi.fn() };
  beforeEach(() => {
    vi.clearAllMocks();
    api.perfis.mockReturnValue(of(dados));
    api.alterarPerfil.mockReturnValue(of(dados));
    TestBed.configureTestingModule({
      imports: [PermissoesComponent],
      providers: [
        { provide: IdentidadeApiService, useValue: api },
        { provide: ColaboradoresApiService, useValue: { listarAtivos: () => of([]) } },
      ],
    });
  });
  it('shows only the allowed roles and protects accounts marked read-only', () => {
    const component = TestBed.createComponent(PermissoesComponent).componentInstance;
    component.perfis.set({
      ...dados,
      perfisAdministraveis: ['GESTOR', 'FUNCIONARIO_RH'],
      podeAlterar: false,
    });
    component.alterar('GESTOR', true);
    expect(api.alterarPerfil).not.toHaveBeenCalled();
  });
  it('assigns roles and explains that the collaborator must sign in again', () => {
    const component = TestBed.createComponent(PermissoesComponent).componentInstance;
    component.selecionado = 7;
    component.consultar();
    component.alterar('GESTOR', true);
    expect(api.alterarPerfil).toHaveBeenCalledWith(7, 'GESTOR', true);
    expect(component.sucesso()).toContain('entrar novamente');
  });
  it('requires a new read after a forbidden or partial failure', () => {
    const component = TestBed.createComponent(PermissoesComponent).componentInstance;
    component.selecionado = 7;
    component.consultar();
    api.alterarPerfil.mockReturnValue(throwError(() => ({ status: 403 })));
    component.alterar('GESTOR', true);
    expect(component.perfis()).toBeNull();
    expect(component.erro()).toContain('não autoriza');
  });
});
