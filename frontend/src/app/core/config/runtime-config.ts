export interface RuntimeConfig {
  keycloak: {
    url: string;
    realm: string;
    clientId: string;
  };
  apiBasePath: '/api';
}

export async function loadRuntimeConfig(): Promise<RuntimeConfig> {
  const response = await fetch('/assets/runtime-config.json', { cache: 'no-store' });
  if (!response.ok) {
    throw new Error('Não foi possível carregar a configuração pública da aplicação.');
  }

  return validateRuntimeConfig(await response.json());
}

export function validateRuntimeConfig(value: unknown): RuntimeConfig {
  if (!isRecord(value) || !isRecord(value['keycloak']) || value['apiBasePath'] !== '/api') {
    throw new Error('A configuração pública da aplicação é inválida.');
  }

  const { url, realm, clientId } = value['keycloak'];
  if (typeof url !== 'string' || typeof realm !== 'string' || typeof clientId !== 'string') {
    throw new Error('A configuração OIDC pública é inválida.');
  }

  const authority = new URL(url);
  if (authority.protocol !== 'https:' || authority.port || authority.username || authority.password) {
    throw new Error('A URL pública do OIDC deve usar HTTPS sem porta ou credenciais.');
  }

  if (!realm.trim() || !clientId.trim()) {
    throw new Error('Realm ou client ID OIDC ausente.');
  }

  return {
    keycloak: { url: authority.toString().replace(/\/$/, ''), realm, clientId },
    apiBasePath: '/api',
  };
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null;
}
