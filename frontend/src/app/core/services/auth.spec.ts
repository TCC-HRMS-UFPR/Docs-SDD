import { TestBed } from '@angular/core/testing';
import Keycloak from 'keycloak-js';

import { AuthService } from './auth.service';

describe('AuthService', () => {
  const keycloak = {
    authenticated: true,
    resourceAccess: {
      'spring-backend': { roles: ['GESTOR_RH'] },
      'another-client': { roles: ['GESTOR_RH'] },
    } as Record<string, { roles: string[] }>,
    login: vi.fn().mockResolvedValue(undefined),
    logout: vi.fn().mockResolvedValue(undefined),
    accountManagement: vi.fn().mockResolvedValue(undefined),
  };

  let service: AuthService;

  beforeEach(() => {
    keycloak.login.mockClear();
    keycloak.logout.mockClear();
    keycloak.accountManagement.mockClear();
    TestBed.configureTestingModule({
      providers: [{ provide: Keycloak, useValue: keycloak }],
    });
    service = TestBed.inject(AuthService);
  });

  it('uses only roles from the spring-backend client', () => {
    expect(service.hasRhAccess()).toBe(true);

    keycloak.resourceAccess = { 'another-client': { roles: ['GESTOR_RH'] } };
    expect(service.hasRhAccess()).toBe(false);
  });

  it('redirects login and logout to a safe URL in the current public origin', async () => {
    await service.login();
    await service.logout();

    expect(keycloak.login).toHaveBeenCalledWith({
      redirectUri: `${window.location.origin}/dashboard`,
    });
    expect(keycloak.logout).toHaveBeenCalledWith({ redirectUri: `${window.location.origin}/` });
  });

  it('requires fresh authentication and returns security actions to the native page', async () => {
    await service.updatePassword();
    await service.configurarTotp();
    await service.cadastrarPasskey();
    await service.removerCredencial('credential-id');
    for (const action of [
      'UPDATE_PASSWORD',
      'CONFIGURE_TOTP',
      'webauthn-register-passwordless',
      'delete_credential:credential-id',
    ]) {
      expect(keycloak.login).toHaveBeenCalledWith({
        action,
        maxAge: 0,
        redirectUri: window.location.origin + '/trocar-senha',
      });
    }
    expect(keycloak.accountManagement).not.toHaveBeenCalled();
  });
  it('rejects malformed credential identifiers before redirecting', async () => {
    await expect(service.removerCredencial('other:action')).rejects.toThrow();
    expect(keycloak.login).not.toHaveBeenCalled();
  });
});
