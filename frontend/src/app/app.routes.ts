import { Routes } from '@angular/router';
import { LoginComponent } from './features/login/login';
import { HomeComponent } from './features/home/home';
import { TrocarSenhaComponent } from './features/trocar-senha/trocar-senha';
import { AdmissaoDadosPessoaisComponent } from './features/admissao-dados-pessoais/admissao-dados-pessoais';
import { AdmissaoDependentesComponent } from './features/admissao-dependentes/admissao-dependentes';
import { AcessoNegadoComponent } from './features/acesso-negado/acesso-negado';
import { authGuard } from './core/guards/auth-guard';
import { rhAccessGuard } from './core/guards/rh-access-guard';

export const routes: Routes = [
  { path: '', redirectTo: 'login', pathMatch: 'full' },
  { path: 'login', component: LoginComponent },
  { path: 'acesso-negado', component: AcessoNegadoComponent, canActivate: [authGuard] },
  { path: 'dashboard', component: HomeComponent, canActivate: [authGuard] },
  { path: 'trocar-senha', component: TrocarSenhaComponent, canActivate: [authGuard] },
  {
    path: 'rh/admissoes/nova',
    component: AdmissaoDadosPessoaisComponent,
    canActivate: [authGuard, rhAccessGuard],
  },
  {
    path: 'rh/admissoes/:id/dependentes',
    component: AdmissaoDependentesComponent,
    canActivate: [authGuard, rhAccessGuard],
  },
  { path: '**', redirectTo: 'login' },
];
