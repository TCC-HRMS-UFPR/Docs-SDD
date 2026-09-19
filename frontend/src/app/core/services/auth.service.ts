import { Injectable, inject } from '@angular/core';
import Keycloak from 'keycloak-js';
import { BehaviorSubject } from 'rxjs';

const BACKEND_CLIENT_ID = 'spring-backend';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly keycloak = inject(Keycloak);
  private readonly roleSubject = new BehaviorSubject<string>(this.currentRoleLabel());

  readonly role$ = this.roleSubject.asObservable();

  isAuthenticated(): boolean {
    return this.keycloak.authenticated === true;
  }

  hasRhAccess(): boolean {
    return this.hasAnyRole('FUNCIONARIO_RH', 'GESTOR_RH');
  }

  hasAnyRole(...roles: string[]): boolean {
    const grantedRoles = this.keycloak.resourceAccess?.[BACKEND_CLIENT_ID]?.roles ?? [];
    return roles.some((role) => grantedRoles.includes(role));
  }

  async login(): Promise<void> {
    await this.keycloak.login({ redirectUri: this.applicationUrl('/dashboard') });
  }

  async logout(): Promise<void> {
    await this.keycloak.logout({ redirectUri: this.applicationUrl('/') });
  }

  async updatePassword(): Promise<void> {
    await this.keycloak.login({
      action: 'UPDATE_PASSWORD',
      redirectUri: this.applicationUrl('/dashboard'),
    });
  }

  private currentRoleLabel(): string {
    if (this.hasAnyRole('GESTOR_RH')) {
      return 'Perfil Gestor de RH';
    }
    if (this.hasAnyRole('FUNCIONARIO_RH')) {
      return 'Funcionário de RH';
    }
    if (this.hasAnyRole('GESTOR')) {
      return 'Perfil Gestor';
    }
    if (this.hasAnyRole('FUNCIONARIO')) {
      return 'Perfil Funcionário';
    }
    return '';
  }

  private applicationUrl(path: '/dashboard' | '/'): string {
    return new URL(path, window.location.origin).toString();
  }
}
