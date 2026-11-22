import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { AuthService } from '../../../core/services/auth.service';
import { AdmissaoApiService } from '../../../core/services/admissao-api.service';
import {
  ColaboradorAtivoDetalheResponse,
  ColaboradoresApiService,
} from '../../../core/services/colaboradores-api.service';
import { OrganogramaApiService } from '../organograma/organograma-api.service';
import { FuncionariosRhComponent } from './rh';

describe('validações do cadastro de colaboradores ativos', () => {
  let component: FuncionariosRhComponent;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: { hasAnyRole: () => false } },
        {
          provide: ColaboradoresApiService,
          useValue: {
            listarAtivos: () => of([]),
            buscarAtivo: () => of(colaborador),
            historicoCadastral: () => of([]),
            historicoContratual: () => of([]),
            listarDependentes: () => of([]),
          },
        },
        { provide: OrganogramaApiService, useValue: { perfil: () => of(null) } },
        {
          provide: AdmissaoApiService,
          useValue: {
            listarCargos: () => of([]),
            listarDepartamentos: () => of([]),
            listarJornadasTrabalho: () => of([]),
          },
        },
      ],
    });
    component = TestBed.runInInjectionContext(() => new FuncionariosRhComponent());
    component.colaborador.set(colaborador);
    component.dadosPessoaisForm.setValue({
      nomeCompleto: colaborador.nomeCompleto,
      sexo: colaborador.sexo,
      estadoCivil: colaborador.estadoCivil,
      rg: '',
      emailPessoal: colaborador.emailPessoal ?? '',
      telefone: '(41) 99999-8888',
      cep: '01001-000',
      logradouro: colaborador.logradouro,
      numero: colaborador.numero,
      complemento: '',
      bairro: colaborador.bairro,
      cidade: colaborador.cidade,
      uf: colaborador.uf,
    });
  });

  it('não apresenta a máscara de CEP ou telefone como alteração cadastral', () => {
    expect(component.camposPessoaisAlterados()).toEqual([]);
    component.dadosPessoaisForm.controls.nomeCompleto.setValue('Outro nome de teste');
    expect(component.camposPessoaisAlterados().map((campo) => campo.rotulo)).toEqual([
      'Nome completo',
    ]);
  });

  it('bloqueia término anterior à vigência e vigência anterior à admissão', () => {
    component.contratoForm.patchValue({ dataVigencia: '2025-01-01', dataTerminoPrevista: '' });
    expect(component.datasContratuaisInvalidas()).toBe(true);
    component.contratoForm.patchValue({
      dataVigencia: '2026-10-11',
      dataTerminoPrevista: '2026-10-10',
    });
    expect(component.datasContratuaisInvalidas()).toBe(true);
    component.contratoForm.patchValue({ dataTerminoPrevista: '2026-11-01' });
    expect(component.datasContratuaisInvalidas()).toBe(false);
  });

  it('mostra o motivo da vigência pelo nome, não pelo código', () => {
    expect(component.rotuloMotivo('REAJUSTE_MERITO')).toBe('Reajuste por mérito');
    expect(component.rotuloMotivo('ADMISSAO')).toBe('Admissão');
  });

  it('não leva a mensagem de alteração contratual para outro colaborador', () => {
    component.sucessoContrato.set(
      'Alteração contratual registrada com vigência a partir de 01/12/2026.',
    );
    component.selecionar(8);
    expect(component.sucessoContrato()).toBe('');
  });
});

const colaborador: ColaboradorAtivoDetalheResponse = {
  id: 7,
  nomeCompleto: 'Pessoa de teste',
  cpf: '11144477735',
  dataNascimento: '1995-06-15',
  sexo: 'FEMININO',
  estadoCivil: 'SOLTEIRO',
  rg: null,
  emailPessoal: 'pessoa@example.test',
  telefone: '41999998888',
  cep: '01001000',
  logradouro: 'Rua de teste',
  numero: '1',
  complemento: null,
  bairro: 'Bairro',
  cidade: 'Cidade',
  uf: 'SP',
  contrato: {
    id: 12,
    matricula: 'MAT-00000012',
    tipoContrato: 'CLT_PRAZO_INDETERMINADO',
    dataAdmissao: '2026-10-01',
    dataTerminoPrevista: null,
    remuneracaoAtual: 3500,
    clausulaAssecuratoria: false,
    cargoId: 8,
    cargo: 'Cargo',
    departamentoId: 9,
    departamento: 'Departamento',
    jornadaTrabalhoId: 10,
    jornadaTrabalho: 'Jornada',
  },
};
