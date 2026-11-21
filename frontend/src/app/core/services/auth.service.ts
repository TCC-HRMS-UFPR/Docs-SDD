import { Injectable, inject } from '@angular/core';
import Keycloak from 'keycloak-js';
import { BehaviorSubject, map, Observable } from 'rxjs';
import { Perfil, PERFIS } from '../auth/roles';

const BACKEND_CLIENT_ID = 'spring-backend';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly keycloak = inject(Keycloak);
  private readonly roleSubject = new BehaviorSubject<string>(this.currentRoleLabel());

  readonly role$ = this.roleSubject.asObservable();

  // A herança de perfis é feita no Keycloak (papéis compostos de spring-backend); aqui só se lê o token.
  readonly perfisEfetivos$: Observable<Perfil[]> = this.role$.pipe(
    map(() => this.perfisEfetivos()),
  );

  isAuthenticated(): boolean {
    return this.keycloak.authenticated === true;
  }

  /** Username do token (ex.: "colaborador-7"). */
  usernameAtual(): string | null {
    const valor = (this.keycloak.tokenParsed as { preferred_username?: unknown } | undefined)
      ?.preferred_username;
    return typeof valor === 'string' ? valor : null;
  }

  nomeAtual(): string | null {
    const valor = (this.keycloak.tokenParsed as { name?: unknown } | undefined)?.name;
    return typeof valor === 'string' ? valor : null;
  }

  hasRhAccess(): boolean {
    return this.hasAnyRole('FUNCIONARIO_RH', 'GESTOR_RH');
  }

  hasAnyRole(...roles: string[]): boolean {
    const grantedRoles = this.keycloak.resourceAccess?.[BACKEND_CLIENT_ID]?.roles ?? [];
    return roles.some((role) => grantedRoles.includes(role));
  }

  perfisEfetivos(): Perfil[] {
    return PERFIS.filter((perfil) => this.hasAnyRole(perfil));
  }

  temAlgumDosPerfis(exigidos: Perfil[]): boolean {
    return this.hasAnyRole(...exigidos);
  }

  async login(): Promise<void> {
    await this.keycloak.login({ redirectUri: this.applicationUrl('/dashboard') });
  }

  async logout(): Promise<void> {
    await this.keycloak.logout({ redirectUri: this.applicationUrl('/') });
  }

  async updatePassword(): Promise<void> {
    await this.acaoSeguranca('UPDATE_PASSWORD');
  }
  async configurarTotp(): Promise<void> {
    await this.acaoSeguranca('CONFIGURE_TOTP');
  }
  async cadastrarPasskey(): Promise<void> {
    await this.acaoSeguranca('webauthn-register-passwordless');
  }
  async removerCredencial(id: string): Promise<void> {
    if (!/^[a-zA-Z0-9-]+$/.test(id)) throw new Error('Identificador de credencial inválido.');
    await this.acaoSeguranca(`delete_credential:${id}`);
  }
  private async acaoSeguranca(action: string): Promise<void> {
    await this.keycloak.login({
      action,
      maxAge: 0,
      redirectUri: this.applicationUrl('/trocar-senha'),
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

  private applicationUrl(path: '/dashboard' | '/' | '/trocar-senha'): string {
    return new URL(path, window.location.origin).toString();
  }
}
