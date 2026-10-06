import { TestBed } from '@angular/core/testing';
import { provideRouter, Route } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import Keycloak from 'keycloak-js';
import { of } from 'rxjs';

import { routes } from './app.routes';
import { authGuard } from './core/guards/auth-guard';
import { rhAccessGuard } from './core/guards/rh-access-guard';
import { AuthService } from './core/services/auth.service';
import { AdmissaoDependentesComponent } from './features/admissao-dependentes/admissao-dependentes';
import { DepartamentosComponent } from './features/rh-admin/departamentos/departamentos';
import { EstabelecimentosComponent } from './features/rh-admin/estabelecimentos/estabelecimentos';
import { FolhaPagamentoComponent } from './features/rh/folha-pagamento/folha-pagamento';
import { JornadaCompetenciaComponent } from './features/rh/folha-pagamento/jornada-competencia';
import { RevisaoFolhaComponent } from './features/rh/folha-pagamento/revisao-folha';

describe('rotas de admissão', () => {
  it('configura a rota de dependentes com os mesmos guards da admissão inicial', () => {
    const route = routes.find((candidate) => candidate.path === 'rh/admissoes/:id/dependentes');

    expect(route?.component).toBe(AdmissaoDependentesComponent);
    expect(route?.canActivate).toEqual([authGuard, rhAccessGuard]);
  });

  it('alcança a continuação de dependentes para um usuário autenticado do RH', async () => {
    await TestBed.configureTestingModule({
      providers: [
        provideRouter(routes),
        {
          provide: AuthService,
          useValue: {
            role$: of('Funcionário de RH'),
            perfisEfetivos$: of(['FUNCIONARIO_RH']),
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
    const component = await harness.navigateByUrl(
      '/rh/admissoes/7/dependentes',
      AdmissaoDependentesComponent,
    );

    expect(component.admissaoId).toBe('7');
    expect(harness.routeNativeElement?.textContent).toContain('Passo 2 de 4');
  });
});

describe('rotas do Gestor de RH', () => {
  function rotaGestorRh(): Route | undefined {
    const painel = routes.find((route) => route.path === '');
    return painel?.children?.find((route) => route.path === 'gestor-rh');
  }

  it('carrega os cadastros de departamentos e estabelecimentos sob demanda', async () => {
    const rotasAdministrativas = rotaGestorRh()?.children;
    const rotaDepartamentos = rotasAdministrativas?.find((route) => route.path === 'departamentos');
    const rotaEstabelecimentos = rotasAdministrativas?.find(
      (route) => route.path === 'estabelecimentos',
    );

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

  it('registra competências, jornada e revisão na área de RH', async () => {
    const rotas = rotasFolha();
    const competencias = rotas?.find((route) => route.path === 'folha');
    const jornada = rotas?.find(
      (route) => route.path === 'folha/competencias/:competenciaId/jornada',
    );
    const revisao = rotas?.find(
      (route) => route.path === 'folha/competencias/:competenciaId/revisao',
    );

    expect(competencias?.component).toBe(FolhaPagamentoComponent);
    expect(await jornada?.loadComponent?.()).toBe(JornadaCompetenciaComponent);
    expect(await revisao?.loadComponent?.()).toBe(RevisaoFolhaComponent);
  });
});
