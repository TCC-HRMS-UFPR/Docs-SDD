import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { createAuthGuard } from 'keycloak-angular';
import { AuthService } from '../services/auth.service';

const BACKEND_CLIENT_ID = 'spring-backend';

export const rhAccessGuard = createAuthGuard<CanActivateFn>(async (_route, _state, authData) => {
  if (!authData.authenticated) {
    await inject(AuthService).login();
    return false;
  }

  const backendRoles = authData.grantedRoles.resourceRoles[BACKEND_CLIENT_ID] ?? [];
  if (backendRoles.some((role) => role === 'FUNCIONARIO_RH' || role === 'GESTOR_RH')) {
    return true;
  }

  return inject(Router).createUrlTree(['/acesso-negado']);
});
