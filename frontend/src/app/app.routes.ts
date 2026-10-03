import { Routes } from '@angular/router';
import { LoginComponent } from './features/login/login';
import { HomeComponent } from './features/home/home';
import { TrocarSenhaComponent } from './features/trocar-senha/trocar-senha';
import { PainelLayoutComponent } from './layout/painel/painel';
import { AcessoNegadoComponent } from './features/acesso-negado/acesso-negado';
import { authGuard } from './core/guards/auth-guard';
import { rhAccessGuard } from './core/guards/rh-access-guard';
import { canMatchPerfis, guardDePerfis } from './core/guards/role-guard';

import { MeuCadastroComponent } from './features/funcionario/meu-cadastro/meu-cadastro';
import { HoleritesComponent } from './features/funcionario/holerites/holerites';
import { InformesRendimentoComponent } from './features/funcionario/informes-rendimento/informes-rendimento';
import { HistoricoEmpresaComponent } from './features/funcionario/historico-empresa/historico-empresa';

import { FeriasSolicitarComponent } from './features/ferias/solicitar/solicitar';
import { FeriasSolicitacoesComponent } from './features/ferias/solicitacoes/solicitacoes';
import { FeriasCalendarioComponent } from './features/ferias/calendario/calendario';
import { FeriasQuitadasComponent } from './features/ferias/quitadas/quitadas';

import { OrganogramaComponent } from './features/funcionarios/organograma/organograma';
import { EquipeComponent } from './features/funcionarios/equipe/equipe';

import { FeriasAprovacoesComponent } from './features/gestao/ferias-aprovacoes/ferias-aprovacoes';

import { ReciboFeriasComponent } from './features/rh/recibo-ferias/recibo-ferias';
import { RescisaoComponent } from './features/rh/rescisao/rescisao';
import { JornadaComponent } from './features/rh/jornada/jornada';
import { ContratosTemplatesComponent } from './features/rh/contratos-templates/contratos-templates';
import { ContratosRubricasComponent } from './features/rh/contratos-rubricas/contratos-rubricas';
import { FolhaPagamentoComponent } from './features/rh/folha-pagamento/folha-pagamento';

import { RubricasComponent } from './features/rh-admin/rubricas/rubricas';
import { CargosComponent } from './features/rh-admin/cargos/cargos';
import { EmpresaComponent } from './features/rh-admin/empresa/empresa';
import { FolhaFechamentoComponent } from './features/rh-admin/folha-fechamento/folha-fechamento';
import { LogsComponent } from './features/rh-admin/logs/logs';

export const routes: Routes = [
  { path: 'login', component: LoginComponent },
  { path: 'acesso-negado', component: AcessoNegadoComponent, canActivate: [authGuard] },

  // Admissão funcional (vinda da main), mantida fora do layout com painel
  {
    path: 'rh/admissoes/nova',
    loadComponent: () =>
      import('./features/admissao-dados-pessoais/admissao-dados-pessoais').then(
        (module) => module.AdmissaoDadosPessoaisComponent,
      ),
    canActivate: [authGuard, rhAccessGuard],
  },
  {
    path: 'rh/admissoes/:id/dependentes',
    loadComponent: () =>
      import('./features/admissao-dependentes/admissao-dependentes').then(
        (module) => module.AdmissaoDependentesComponent,
      ),
    canActivate: [authGuard, rhAccessGuard],
  },
  {
    path: 'rh/admissoes/:id/dados-pessoais',
    loadComponent: () =>
      import('./features/admissao-dados-pessoais/admissao-dados-pessoais').then(
        (module) => module.AdmissaoDadosPessoaisComponent,
      ),
    canActivate: [authGuard, rhAccessGuard],
  },
  {
    path: 'rh/admissoes/:id/documentos',
    loadComponent: () =>
      import('./features/admissao-documentos/admissao-documentos').then(
        (module) => module.AdmissaoDocumentosComponent,
      ),
    canActivate: [authGuard, rhAccessGuard],
  },
  {
    path: 'rh/admissoes/:id/contrato',
    loadComponent: () =>
      import('./features/admissao-contrato/admissao-contrato').then(
        (module) => module.AdmissaoContratoComponent,
      ),
    canActivate: [authGuard, rhAccessGuard],
  },
  {
    path: 'rh/admissoes/:id/revisao',
    loadComponent: () =>
      import('./features/admissao-revisao/admissao-revisao').then(
        (module) => module.AdmissaoRevisaoComponent,
      ),
    canActivate: [authGuard, rhAccessGuard],
  },

  {
    path: '',
    component: PainelLayoutComponent,
    canActivate: [authGuard],
    children: [
      { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
      { path: 'dashboard', component: HomeComponent },
      { path: 'trocar-senha', component: TrocarSenhaComponent },

      // Telas comuns a todo mundo logado
      //{ path: 'funcionario/cadastro', component: MeuCadastroComponent },
      //{ path: 'funcionario/holerites', component: HoleritesComponent },
      //{ path: 'funcionario/informes', component: InformesRendimentoComponent },
      //{ path: 'funcionario/historico', component: HistoricoEmpresaComponent },

      // Férias do funcionário
      //{ path: 'ferias/solicitar', component: FeriasSolicitarComponent },
      //{ path: 'ferias/solicitacoes', component: FeriasSolicitacoesComponent },
      //{ path: 'ferias/calendario', component: FeriasCalendarioComponent },
      //{ path: 'ferias/quitadas', component: FeriasQuitadasComponent },

      // Gotcha: /funcionarios muda de componente conforme o perfil.
      // A ordem importa: roles mais específicas primeiro.
      {
        path: 'funcionario',
        canMatch: [canMatchPerfis('FUNCIONARIO_RH', 'GESTOR_RH')],
        loadComponent: () =>
          import('./features/funcionarios/rh/rh').then((module) => module.FuncionariosRhComponent),
      },
      {
        path: 'funcionario',
        canMatch: [canMatchPerfis('GESTOR')],
        component: EquipeComponent,
      },
      {
        path: 'funcionario',
        canMatch: [canMatchPerfis('FUNCIONARIO')],
        component: OrganogramaComponent,
      },

      // Gestão (Gestor e Gestor de RH)
      {
        path: 'gestor',
        canActivate: [guardDePerfis('GESTOR')],
        children: [
          //{ path: 'ferias/aprovacoes', component: FeriasAprovacoesComponent },
        ],
      },

      // RH operacional (Funcionário de RH e Gestor de RH)
      {
        path: 'funcionario-rh',
        canActivate: [guardDePerfis('FUNCIONARIO_RH')],
        children: [
          //{ path: 'ferias/recibo', component: ReciboFeriasComponent },
          //{ path: 'rescisao', component: RescisaoComponent },
          //{ path: 'jornada', component: JornadaComponent },
          //{ path: 'contratos/templates', component: ContratosTemplatesComponent },
          //{ path: 'contratos/rubricas', component: ContratosRubricasComponent },
          //{ path: 'folha', component: FolhaPagamentoComponent },
        ],
      },

      // Administração (só Gestor de RH)
      {
        path: 'gestor-rh',
        canActivate: [guardDePerfis('GESTOR_RH')],
        children: [
          //{ path: 'rubricas', component: RubricasComponent },
          { path: 'cargos', component: CargosComponent },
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
          //{ path: 'empresa', component: EmpresaComponent },
          //{ path: 'folha/fechamento', component: FolhaFechamentoComponent },
          //{ path: 'logs', component: LogsComponent },
        ],
      },
    ],
  },

  { path: '**', redirectTo: 'login' },
];
