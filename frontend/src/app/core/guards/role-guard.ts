import { inject } from '@angular/core';
import { CanActivateFn, CanMatchFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { Perfil } from '../auth/roles';

/**
 * Guard de perfil para rotas que exigem um perfil mínimo.
 *
 * A verificação usa os perfis EFETIVOS (principal + herdados). Por isso
 * GESTOR_RH passa em rotas de GESTOR, FUNCIONARIO_RH e FUNCIONARIO.
 */
export const guardDePerfis =
  (...perfisExigidos: Perfil[]): CanActivateFn =>
  () => {
    const auth = inject(AuthService);
    const router = inject(Router);

    if (!auth.isAuthenticated()) {
      return router.createUrlTree(['/login']);
    }

    if (auth.temAlgumDosPerfis(perfisExigidos)) {
      return true;
    }

    return router.createUrlTree(['/acesso-negado']);
  };

/**
 * Guarda de correspondência para rotas com o mesmo caminho: mesmo caminho de rota com pequenas
 * variações entre perfis. O Angular avalia as rotas na ordem declarada e usa
 * a primeira cujo canMatch retornar true, então as roles mais específicas
 * devem vir primeiro.
 *
 * Exemplo em app.routes.ts: /funcionarios vira Organograma para FUNCIONARIO,
 * Minha equipe para GESTOR e visão RH para FUNCIONARIO_RH/GESTOR_RH.
 */
export const canMatchPerfis =
  (...perfisExigidos: Perfil[]): CanMatchFn =>
  () => {
    const auth = inject(AuthService);
    const router = inject(Router);

    if (!auth.isAuthenticated()) {
      return router.createUrlTree(['/login']);
    }

    return auth.temAlgumDosPerfis(perfisExigidos);
  };
