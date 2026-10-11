import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideRouter } from '@angular/router';
import { providePrimeNG } from 'primeng/config';
import {
  AutoRefreshTokenService,
  createInterceptorCondition,
  INCLUDE_BEARER_TOKEN_INTERCEPTOR_CONFIG,
  includeBearerTokenInterceptor,
  provideKeycloak,
  UserActivityService,
  withAutoRefreshToken,
} from 'keycloak-angular';

import { routes } from './app.routes';
import { RuntimeConfig } from './core/config/runtime-config';
import { VolsungPreset } from './core/theme/volsung.preset';
import { ptBrTranslations } from './core/config/pt-br';

export const apiBearerCondition = createInterceptorCondition({
  urlPattern: /^\/api(?:\/|$)/,
  bearerPrefix: 'Bearer',
});

export const keycloakInitOptions = {
  onLoad: 'check-sso' as const,
  pkceMethod: 'S256' as const,
  checkLoginIframe: false,
};

export function createAppConfig(runtimeConfig: RuntimeConfig): ApplicationConfig {
  return {
    providers: [
      provideBrowserGlobalErrorListeners(),
      provideKeycloak({
        config: runtimeConfig.keycloak,
        initOptions: keycloakInitOptions,
        features: [
          withAutoRefreshToken({
            onInactivityTimeout: 'logout',
            sessionTimeout: 30 * 60 * 1000,
          }),
        ],
        providers: [AutoRefreshTokenService, UserActivityService],
      }),
      {
        provide: INCLUDE_BEARER_TOKEN_INTERCEPTOR_CONFIG,
        useValue: [apiBearerCondition],
      },
      provideHttpClient(withInterceptors([includeBearerTokenInterceptor])),
      provideRouter(routes),
      providePrimeNG({
        translation: ptBrTranslations,
        theme: {
          preset: VolsungPreset,
          options: {
            darkModeSelector: '.volsung-dark',
          },
        },
      }),
    ],
  };
}
