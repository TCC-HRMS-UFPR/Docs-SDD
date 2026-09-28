import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, CanActivateFn, Router, RouterStateSnapshot, provideRouter } from '@angular/router';
import Keycloak from 'keycloak-js';

import { authGuard } from './auth-guard';
import { rhAccessGuard } from './rh-access-guard';
import { AuthService } from '../services/auth.service';

describe('guards OIDC', () => {
  const keycloak = {
    authenticated: false,
    resourceAccess: {} as Record<string, { roles: string[] }>,
    realmAccess: { roles: [] as string[] },
  };
  const authService = { login: vi.fn().mockResolvedValue(undefined) };

  const state = { url: '/rh/admissoes/nova' } as RouterStateSnapshot;
  const route = {} as ActivatedRouteSnapshot;

  beforeEach(() => {
    keycloak.authenticated = false;
    keycloak.resourceAccess = {};
    authService.login.mockClear();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: Keycloak, useValue: keycloak },
        { provide: AuthService, useValue: authService },
      ],
    });
  });

  it('starts OIDC login for an unauthenticated route', async () => {
    const result = await TestBed.runInInjectionContext(() => (authGuard as CanActivateFn)(route, state));

    expect(result).toBe(false);
    expect(authService.login).toHaveBeenCalledWith();
  });

  it('allows the RH route only for roles in spring-backend', async () => {
    keycloak.authenticated = true;
    keycloak.resourceAccess = { 'spring-backend': { roles: ['FUNCIONARIO_RH'] } };

    const allowed = await TestBed.runInInjectionContext(() => (rhAccessGuard as CanActivateFn)(route, state));
    expect(allowed).toBe(true);

    keycloak.resourceAccess = { 'another-client': { roles: ['FUNCIONARIO_RH'] } };
    const denied = await TestBed.runInInjectionContext(() => (rhAccessGuard as CanActivateFn)(route, state));

    expect(denied).toBeInstanceOf(Object);
    expect((denied as ReturnType<Router['parseUrl']>).toString()).toBe('/acesso-negado');
  });
});
