import { Routes } from '@angular/router';
import { LoginComponent } from './features/login/login';
import { HomeComponent } from './features/home/home';
import { TrocarSenhaComponent } from './features/trocar-senha/trocar-senha';
import { authGuard } from './core/guards/auth-guard';

export const routes: Routes = [
  { path: '', redirectTo: 'login', pathMatch: 'full' },
  { path: 'login', component: LoginComponent },
  { path: 'dashboard', component: HomeComponent, canActivate: [authGuard] },
  { path: 'trocar-senha', component: TrocarSenhaComponent, canActivate: [authGuard] },
  { path: '**', redirectTo: 'login' }
];