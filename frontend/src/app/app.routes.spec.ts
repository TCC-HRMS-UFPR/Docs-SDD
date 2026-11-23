import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { By } from '@angular/platform-browser';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Route } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import Keycloak from 'keycloak-js';
import { of } from 'rxjs';

import { routes } from './app.routes';
import { authGuard } from './core/guards/auth-guard';
import { rhAccessGuard } from './core/guards/rh-access-guard';
import { AuthService } from './core/services/auth.service';
import { PainelLayoutComponent } from './layout/painel/painel';
import { AdmissoesEmAndamentoComponent } from './features/admissoes-em-andamento/admissoes-em-andamento';
import { AdmissaoDadosPessoaisComponent } from './features/admissao-dados-pessoais/admissao-dados-pessoais';
import { AdmissaoDependentesComponent } from './features/admissao-dependentes/admissao-dependentes';
import { AdmissaoDocumentosComponent } from './features/admissao-documentos/admissao-documentos';
import { AdmissaoContratoComponent } from './features/admissao-contrato/admissao-contrato';
import { AdmissaoRevisaoComponent } from './features/admissao-revisao/admissao-revisao';
import { DepartamentosComponent } from './features/rh-admin/departamentos/departamentos';
import { EmpresaComponent } from './features/rh-admin/empresa/empresa';
import { EstabelecimentosComponent } from './features/rh-admin/estabelecimentos/estabelecimentos';
import { CargosComponent } from './features/rh-admin/cargos/cargos';
import { CompetenciasFolhaComponent } from './features/folha/competencias-folha';
import { EventosJornadaComponent } from './features/folha/eventos-jornada';
import { RevisaoCompetenciaComponent } from './features/folha/revisao-competencia';
import { MotorCalculoComponent } from './features/folha/motor/motor-calculo';
import { JornadaComponent } from './features/rh/jornada/jornada';

describe('rotas de admissão', () => {
  it('configura as telas de admissão dentro do painel, com os guards de admissão', async () => {
    const painel = routes.find((candidate) => candidate.component === PainelLayoutComponent);
    expect(painel?.canActivate).toEqual([authGuard]);

    const passos = [
      ['rh/admissoes', AdmissoesEmAndamentoComponent],
      ['rh/admissoes/nova', AdmissaoDadosPessoaisComponent],
      ['rh/admissoes/:id/dados-pessoais', AdmissaoDadosPessoaisComponent],
      ['rh/admissoes/:id/dependentes', AdmissaoDependentesComponent],
      ['rh/admissoes/:id/documentos', AdmissaoDocumentosComponent],
      ['rh/admissoes/:id/contrato', AdmissaoContratoComponent],
      ['rh/admissoes/:id/revisao', AdmissaoRevisaoComponent],
    ] as const;

    for (const [path, component] of passos) {
      expect(routes.some((candidate) => candidate.path === path)).toBe(false);
      const route = painel?.children?.find((candidate) => candidate.path === path);
      expect(await route?.loadComponent?.()).toBe(component);
      expect(route?.canActivate).toEqual([rhAccessGuard]);
    }
  });

  it('alcança a continuação de dependentes para um usuário autenticado do RH', async () => {
    await TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter(routes),
        {
          provide: AuthService,
          useValue: {
            role$: of('Funcionário de RH'),
            perfisEfetivos$: of(['FUNCIONARIO_RH']),
            hasRhAccess: () => false,
            logout: () => undefined,
            login: () => Promise.resolve(),
          },
        },
        {
          provide: Keycloak,
          useValue: {
            authenticated: true,
            resourceAccess: { 'spring-backend': { roles: ['FUNCIONARIO_RH'] } },
            realmAccess: { roles: [] },
          },
        },
      ],
    }).compileComponents();

    const harness = await RouterTestingHarness.create();
    await harness.navigateByUrl('/rh/admissoes/7/dependentes', PainelLayoutComponent);
    TestBed.inject(HttpTestingController)
      .expectOne('/api/admissoes/7')
      .flush(admissaoEmAndamento());
    harness.detectChanges();

    const component = harness.fixture.debugElement.query(By.directive(AdmissaoDependentesComponent))
      .componentInstance as AdmissaoDependentesComponent;
    expect(component.admissaoId).toBe('7');
    expect(harness.routeNativeElement?.textContent).toContain('Passo 2 de 5');
    expect(harness.routeNativeElement?.querySelectorAll('app-sidebar').length).toBe(1);
  });
});

function admissaoEmAndamento() {
  return {
    id: 7,
    status: 'ADMISSAO_EM_ANDAMENTO',
    nomeCompleto: 'Maria de Souza',
    cpf: '11144477735',
    dataNascimento: '1995-06-15',
    sexo: 'FEMININO',
    estadoCivil: 'SOLTEIRO',
    cep: '01001000',
    logradouro: 'Praça da Sé',
    numero: '100',
    complemento: null,
    bairro: 'Sé',
    cidade: 'São Paulo',
    uf: 'SP',
    emailPessoal: 'maria.souza@example.com',
    dependentes: [],
    contrato: null,
  };
}

describe('rotas do Gestor de RH', () => {
  function rotaGestorRh(): Route | undefined {
    const painel = routes.find((route) => route.path === '');
    return painel?.children?.find((route) => route.path === 'gestor-rh');
  }

  it('carrega os cadastros de gestão de RH sob demanda', async () => {
    const rotasAdministrativas = rotaGestorRh()?.children;
    const rotaEmpresa = rotasAdministrativas?.find((route) => route.path === 'empresa');
    const rotaCargos = rotasAdministrativas?.find((route) => route.path === 'cargos');
    const rotaJornadas = rotasAdministrativas?.find((route) => route.path === 'jornadas');
    const rotaDepartamentos = rotasAdministrativas?.find((route) => route.path === 'departamentos');
    const rotaEstabelecimentos = rotasAdministrativas?.find(
      (route) => route.path === 'estabelecimentos',
    );

    expect(rotasAdministrativas?.some((r) => r.path === 'rubricas')).toBe(false);
    expect(
      await rotasAdministrativas?.find((r) => r.path === 'motor-folha')?.loadComponent?.(),
    ).toBe(MotorCalculoComponent);
    expect(await rotaEmpresa?.loadComponent?.()).toBe(EmpresaComponent);
    expect(await rotaCargos?.loadComponent?.()).toBe(CargosComponent);
    expect(await rotaJornadas?.loadComponent?.()).toBe(JornadaComponent);
    expect(await rotaDepartamentos?.loadComponent?.()).toBe(DepartamentosComponent);
    expect(await rotaEstabelecimentos?.loadComponent?.()).toBe(EstabelecimentosComponent);
  });

  it('mantém a área administrativa protegida por perfil', () => {
    const route = rotaGestorRh();

    expect(route).toBeDefined();
    expect(route?.canActivate).toHaveLength(1);
    expect(route?.canActivate?.[0]).toEqual(expect.any(Function));
  });
});

describe('rotas da folha de pagamento', () => {
  function rotasFolha(): Route[] | undefined {
    const painel = routes.find((route) => route.path === '');
    return painel?.children?.find((route) => route.path === 'funcionario-rh')?.children;
  }

  it('registra competências, eventos de jornada e revisão na área de RH', async () => {
    const rotas = rotasFolha();
    const carregar = (caminho: string) =>
      rotas?.find((route) => route.path === caminho)?.loadComponent?.();

    expect(rotas?.map((route) => route.path)).toEqual([
      'folha',
      'folha/competencias/:anoMes/eventos-jornada',
      'folha/competencias/:anoMes/revisao',
    ]);
    expect(await carregar('folha')).toBe(CompetenciasFolhaComponent);
    expect(await carregar('folha/competencias/:anoMes/eventos-jornada')).toBe(
      EventosJornadaComponent,
    );
    expect(await carregar('folha/competencias/:anoMes/revisao')).toBe(RevisaoCompetenciaComponent);
  });
});
