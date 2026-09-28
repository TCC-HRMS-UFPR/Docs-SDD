import { validateRuntimeConfig } from './runtime-config';

describe('validateRuntimeConfig', () => {
  it('accepts only the expected public OIDC configuration', () => {
    expect(
      validateRuntimeConfig({
        keycloak: {
          url: 'https://volsung.asgard-cloud.net/auth',
          realm: 'volsung',
          clientId: 'angular-frontend',
        },
        apiBasePath: '/api',
      }),
    ).toMatchObject({ apiBasePath: '/api' });
  });

  it('rejects an OIDC URL with a port or non-HTTPS scheme', () => {
    expect(() =>
      validateRuntimeConfig({
        keycloak: { url: 'http://localhost:8080/auth', realm: 'volsung', clientId: 'angular-frontend' },
        apiBasePath: '/api',
      }),
    ).toThrow();
  });
});
