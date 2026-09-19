import { CanActivateFn } from '@angular/router';
import { createAuthGuard } from 'keycloak-angular';
import { inject } from '@angular/core';
import { AuthService } from '../services/auth.service';

export const authGuard = createAuthGuard<CanActivateFn>(async (_route, _state, { authenticated }) => {
  if (authenticated) {
    return true;
  }

  await inject(AuthService).login();
  return false;
});
