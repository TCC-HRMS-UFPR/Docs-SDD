import { Route } from '@angular/router';

import { routes } from './app.routes';
import { DepartamentosComponent } from './features/rh-admin/departamentos/departamentos';
import { EstabelecimentosComponent } from './features/rh-admin/estabelecimentos/estabelecimentos';

describe('rotas do Gestor de RH', () => {
  function rotaGestorRh(): Route | undefined {
    const painel = routes.find((route) => route.path === '');
    return painel?.children?.find((route) => route.path === 'gestor-rh');
  }

  it('disponibiliza os cadastros de departamentos e estabelecimentos', () => {
    const rotasAdministrativas = rotaGestorRh()?.children;

    expect(rotasAdministrativas?.find((route) => route.path === 'departamentos')?.component).toBe(
      DepartamentosComponent,
    );
    expect(
      rotasAdministrativas?.find((route) => route.path === 'estabelecimentos')?.component,
    ).toBe(EstabelecimentosComponent);
  });

  it('mantém a área administrativa protegida por perfil', () => {
    const route = rotaGestorRh();

    expect(route).toBeDefined();
    expect(route?.canActivate).toHaveLength(1);
    expect(route?.canActivate?.[0]).toEqual(expect.any(Function));
  });
});
