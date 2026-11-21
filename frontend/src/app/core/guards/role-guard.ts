import { inject } from '@angular/core';
import { CanActivateFn, CanMatchFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { Perfil } from '../auth/roles';

// Libera a rota a quem tem um dos perfis. Como o token já traz os perfis herdados, GESTOR_RH passa
// nas rotas de GESTOR, FUNCIONARIO_RH e FUNCIONARIO. Só controla a navegação: quem autoriza é o backend.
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

// Para o mesmo caminho abrir telas diferentes por perfil. O Angular usa a primeira rota cujo canMatch
// passar, então a mais restrita vem antes: /funcionario é a tela do RH para FUNCIONARIO_RH e GESTOR_RH
// e o organograma para os demais.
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
