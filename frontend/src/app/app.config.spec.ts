import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import Keycloak from 'keycloak-js';
import {
  INCLUDE_BEARER_TOKEN_INTERCEPTOR_CONFIG,
  includeBearerTokenInterceptor,
} from 'keycloak-angular';

import { apiBearerCondition, keycloakInitOptions } from './app.config';

describe('interceptor OIDC', () => {
  const keycloak = {
    authenticated: true,
    token: 'token-de-teste',
    updateToken: vi.fn().mockResolvedValue(false),
  };

  let http: HttpClient;
  let httpTesting: HttpTestingController;

  beforeEach(() => {
    keycloak.updateToken.mockClear();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([includeBearerTokenInterceptor])),
        provideHttpClientTesting(),
        { provide: Keycloak, useValue: keycloak },
        { provide: INCLUDE_BEARER_TOKEN_INTERCEPTOR_CONFIG, useValue: [apiBearerCondition] },
      ],
    });
    http = TestBed.inject(HttpClient);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpTesting.verify());

  it('adds Bearer only to the relative /api contract', async () => {
    http.get('/api/status').subscribe();
    await new Promise((resolve) => setTimeout(resolve));
    const apiRequest = httpTesting.expectOne('/api/status');
    expect(apiRequest.request.headers.get('Authorization')).toBe('Bearer token-de-teste');
    apiRequest.flush({ status: 'UP' });

    http.get('https://viacep.com.br/ws/80000000/json/').subscribe();
    const externalRequest = httpTesting.expectOne('https://viacep.com.br/ws/80000000/json/');
    expect(externalRequest.request.headers.has('Authorization')).toBe(false);
    externalRequest.flush({});
  });
});

describe('inicialização OIDC', () => {
  it('usa check-sso por redirecionamento de primeira parte, sem iframes de terceiros', () => {
    expect(keycloakInitOptions).toEqual({
      onLoad: 'check-sso',
      pkceMethod: 'S256',
      checkLoginIframe: false,
    });
    expect(keycloakInitOptions).not.toHaveProperty('silentCheckSsoRedirectUri');
  });
});
