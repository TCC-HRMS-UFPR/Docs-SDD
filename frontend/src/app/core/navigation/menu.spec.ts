import type { Route } from '@angular/router';

import { routes } from '../../app.routes';
import { MENU_LATERAL } from './menu';

describe('menu de Gestao RH', () => {
  it('aponta os itens ativos para rotas administrativas existentes', () => {
    const painel = routes.find((route) => route.path === '');
    const rotaGestorRh = painel?.children?.find((route) => route.path === 'gestor-rh');
    const secaoGestaoRh = MENU_LATERAL.find((secao) => secao.titulo === 'Gest\u00e3o RH');

    expect(rotaGestorRh).toBeDefined();
    expect(secaoGestaoRh).toBeDefined();

    const caminhosRegistrados = new Set(
      rotaGestorRh?.children?.map((route: Route) => `/gestor-rh/${route.path}`),
    );

    for (const item of secaoGestaoRh?.itens ?? []) {
      expect(caminhosRegistrados.has(item.rota)).toBe(true);
    }
  });
});
