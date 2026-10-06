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

describe('menu de Operações RH', () => {
  it('oferece acesso à folha para Funcionário de RH e Gestor de RH', () => {
    const secao = MENU_LATERAL.find((item) => item.titulo === 'Operações RH');
    const folha = secao?.itens.find((item) => item.rota === '/funcionario-rh/folha');

    expect(folha?.rotulo).toBe('Folha de pagamento');
    expect(folha?.perfis).toEqual(['FUNCIONARIO_RH', 'GESTOR_RH']);
  });
});
