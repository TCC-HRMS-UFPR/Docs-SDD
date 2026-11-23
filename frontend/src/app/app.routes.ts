import { Routes } from '@angular/router';
import { LoginComponent } from './features/login/login';
import { HomeComponent } from './features/home/home';
import { TrocarSenhaComponent } from './features/trocar-senha/trocar-senha';
import { PainelLayoutComponent } from './layout/painel/painel';
import { AcessoNegadoComponent } from './features/acesso-negado/acesso-negado';
import { authGuard } from './core/guards/auth-guard';
import { rhAccessGuard } from './core/guards/rh-access-guard';
import { canMatchPerfis, guardDePerfis } from './core/guards/role-guard';

export const routes: Routes = [
  { path: 'login', component: LoginComponent },
  { path: 'acesso-negado', component: AcessoNegadoComponent, canActivate: [authGuard] },

  {
    path: '',
    component: PainelLayoutComponent,
    canActivate: [authGuard],
    children: [
      { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
      { path: 'dashboard', component: HomeComponent },
      { path: 'trocar-senha', component: TrocarSenhaComponent },
      {
        path: 'rh/admissoes',
        loadComponent: () =>
          import('./features/admissoes-em-andamento/admissoes-em-andamento').then(
            (module) => module.AdmissoesEmAndamentoComponent,
          ),
        canActivate: [rhAccessGuard],
      },
      {
        path: 'rh/admissoes/nova',
        loadComponent: () =>
          import('./features/admissao-dados-pessoais/admissao-dados-pessoais').then(
            (module) => module.AdmissaoDadosPessoaisComponent,
          ),
        canActivate: [rhAccessGuard],
      },
      {
        path: 'rh/admissoes/:id/dependentes',
        loadComponent: () =>
          import('./features/admissao-dependentes/admissao-dependentes').then(
            (module) => module.AdmissaoDependentesComponent,
          ),
        canActivate: [rhAccessGuard],
      },
      {
        path: 'rh/admissoes/:id/dados-pessoais',
        loadComponent: () =>
          import('./features/admissao-dados-pessoais/admissao-dados-pessoais').then(
            (module) => module.AdmissaoDadosPessoaisComponent,
          ),
        canActivate: [rhAccessGuard],
      },
      {
        path: 'rh/admissoes/:id/documentos',
        loadComponent: () =>
          import('./features/admissao-documentos/admissao-documentos').then(
            (module) => module.AdmissaoDocumentosComponent,
          ),
        canActivate: [rhAccessGuard],
      },
      {
        path: 'rh/admissoes/:id/contrato',
        loadComponent: () =>
          import('./features/admissao-contrato/admissao-contrato').then(
            (module) => module.AdmissaoContratoComponent,
          ),
        canActivate: [rhAccessGuard],
      },
      {
        path: 'rh/admissoes/:id/revisao',
        loadComponent: () =>
          import('./features/admissao-revisao/admissao-revisao').then(
            (module) => module.AdmissaoRevisaoComponent,
          ),
        canActivate: [rhAccessGuard],
      },
      {
        path: 'holerites',
        canActivate: [guardDePerfis('FUNCIONARIO', 'GESTOR', 'FUNCIONARIO_RH', 'GESTOR_RH')],
        loadComponent: () =>
          import('./features/folha/meus-holerites').then((module) => module.MeusHoleritesComponent),
      },
      {
        path: 'organograma',
        canActivate: [guardDePerfis('FUNCIONARIO', 'GESTOR', 'FUNCIONARIO_RH', 'GESTOR_RH')],
        loadComponent: () =>
          import('./features/funcionarios/organograma/organograma').then(
            (module) => module.OrganogramaComponent,
          ),
      },

      {
        path: 'funcionario',
        canMatch: [canMatchPerfis('FUNCIONARIO_RH', 'GESTOR_RH')],
        loadComponent: () =>
          import('./features/funcionarios/rh/rh').then((module) => module.FuncionariosRhComponent),
      },
      {
        path: 'equipe',
        canActivate: [guardDePerfis('GESTOR')],
        loadComponent: () =>
          import('./features/funcionarios/equipe/equipe').then((module) => module.EquipeComponent),
      },
      {
        path: 'funcionario',
        canMatch: [canMatchPerfis('FUNCIONARIO')],
        loadComponent: () =>
          import('./features/funcionarios/organograma/organograma').then(
            (module) => module.OrganogramaComponent,
          ),
      },

      {
        path: 'funcionario-rh',
        canActivate: [guardDePerfis('FUNCIONARIO_RH')],
        children: [
          {
            path: 'folha',
            loadComponent: () =>
              import('./features/folha/competencias-folha').then(
                (module) => module.CompetenciasFolhaComponent,
              ),
          },
          {
            path: 'folha/competencias/:anoMes/eventos-jornada',
            loadComponent: () =>
              import('./features/folha/eventos-jornada').then(
                (module) => module.EventosJornadaComponent,
              ),
          },
          {
            path: 'folha/competencias/:anoMes/revisao',
            loadComponent: () =>
              import('./features/folha/revisao-competencia').then(
                (module) => module.RevisaoCompetenciaComponent,
              ),
          },
        ],
      },

      {
        path: 'gestor-rh',
        canActivate: [guardDePerfis('GESTOR_RH')],
        children: [
          {
            path: 'motor-folha',
            loadComponent: () =>
              import('./features/folha/motor/motor-calculo').then((m) => m.MotorCalculoComponent),
          },
          {
            path: 'auditoria',
            loadComponent: () =>
              import('./features/rh-admin/logs/logs').then((m) => m.LogsComponent),
          },
          {
            path: 'permissoes',
            loadComponent: () =>
              import('./features/rh-admin/permissoes/permissoes').then(
                (m) => m.PermissoesComponent,
              ),
          },
          {
            path: 'empresa',
            loadComponent: () =>
              import('./features/rh-admin/empresa/empresa').then((m) => m.EmpresaComponent),
          },
          {
            path: 'cargos',
            loadComponent: () =>
              import('./features/rh-admin/cargos/cargos').then((m) => m.CargosComponent),
          },
          {
            path: 'jornadas',
            loadComponent: () =>
              import('./features/rh/jornada/jornada').then((m) => m.JornadaComponent),
          },
          {
            path: 'departamentos',
            loadComponent: () =>
              import('./features/rh-admin/departamentos/departamentos').then(
                (module) => module.DepartamentosComponent,
              ),
          },
          {
            path: 'estabelecimentos',
            loadComponent: () =>
              import('./features/rh-admin/estabelecimentos/estabelecimentos').then(
                (module) => module.EstabelecimentosComponent,
              ),
          },
        ],
      },
    ],
  },

  { path: '**', redirectTo: 'login' },
];
