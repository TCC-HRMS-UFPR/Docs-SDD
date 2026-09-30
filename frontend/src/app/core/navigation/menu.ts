import { Perfil } from '../auth/roles';

export interface ItemMenu {
  rotulo: string;
  rota: string;
  /** Perfis mínimos: o item aparece se o usuário tiver ao menos um deles. */
  perfis: Perfil[];
}

export interface SecaoMenu {
  titulo: string;
  itens: ItemMenu[];
}

export const MENU_LATERAL: SecaoMenu[] = [
  {
    titulo: 'Geral',
    itens: [
      { rotulo: 'Página inicial', rota: '/dashboard', perfis: ['FUNCIONARIO', 'GESTOR', 'FUNCIONARIO_RH', 'GESTOR_RH'] },
      //{ rotulo: 'Meu cadastro', rota: '/funcionario/cadastro', perfis: ['FUNCIONARIO'] },
      //{ rotulo: 'Holerites', rota: '/funcionario/holerites', perfis: ['FUNCIONARIO'] },
      //{ rotulo: 'Informes de rendimento', rota: '/funcionario/informes', perfis: ['FUNCIONARIO'] },
      //{ rotulo: 'Histórico na empresa', rota: '/funcionario/historico', perfis: ['FUNCIONARIO'] },
      //{ rotulo: 'Funcionários', rota: '/funcionarios', perfis: ['FUNCIONARIO'] },
      //{ rotulo: 'Solicitar férias', rota: '/ferias/solicitar', perfis: ['FUNCIONARIO'] },
      //{ rotulo: 'Minhas solicitações', rota: '/ferias/solicitacoes', perfis: ['FUNCIONARIO'] },
      //{ rotulo: 'Calendário de férias', rota: '/ferias/calendario', perfis: ['FUNCIONARIO'] },
      //{ rotulo: 'Férias quitadas', rota: '/ferias/quitadas', perfis: ['FUNCIONARIO'] },
      //{ rotulo: 'Trocar senha', rota: '/trocar-senha', perfis: ['FUNCIONARIO'] },
    ],
  },
  {
    titulo: 'Gestão',
    itens: [/*{ rotulo: 'Em desenvolvimento', rota: '/gestao/ferias/aprovacoes', perfis: ['GESTOR'] }*/],
  },
  {
    titulo: 'Operações RH',
    itens: [
      { rotulo: 'Em desenvolvimento', rota: '/rh/admissoes/nova', perfis: ['FUNCIONARIO_RH', 'GESTOR_RH'] }
      //{ rotulo: 'Admissão', rota: '/rh/admissoes/nova', perfis: ['FUNCIONARIO_RH', 'GESTOR_RH'] },
      //{ rotulo: 'Recibo de férias', rota: '/rh/ferias/recibo', perfis: ['FUNCIONARIO_RH', 'GESTOR_RH'] },
      //{ rotulo: 'Rescisão', rota: '/rh/rescisao', perfis: ['FUNCIONARIO_RH', 'GESTOR_RH'] },
      //{ rotulo: 'Jornada', rota: '/rh/jornada', perfis: ['FUNCIONARIO_RH', 'GESTOR_RH'] },
      //{ rotulo: 'Templates de contrato', rota: '/rh/contratos/templates', perfis: ['FUNCIONARIO_RH', 'GESTOR_RH'] },
      //{ rotulo: 'Contratos e rubricas', rota: '/rh/contratos/rubricas', perfis: ['FUNCIONARIO_RH', 'GESTOR_RH'] },
      //{ rotulo: 'Folha de pagamento', rota: '/rh/folha', perfis: ['FUNCIONARIO_RH', 'GESTOR_RH'] },
    ],
  },
  {
    titulo: 'Gestão RH',
    itens: [
      //{ rotulo: 'Rubricas', rota: '/rh-admin/rubricas', perfis: ['GESTOR_RH'] },
      //{ rotulo: 'Cargos', rota: '/rh-admin/cargos', perfis: ['GESTOR_RH'] },
      { rotulo: 'Departamentos', rota: '/gestor-rh/departamentos', perfis: ['GESTOR_RH'] },
      { rotulo: 'Estabelecimentos', rota: '/gestor-rh/estabelecimentos', perfis: ['GESTOR_RH'] },
      //{ rotulo: 'Empresa', rota: '/rh-admin/empresa', perfis: ['GESTOR_RH'] },
      //{ rotulo: 'Fechamento de folha', rota: '/rh-admin/folha/fechamento', perfis: ['GESTOR_RH'] },
      //{ rotulo: 'Auditoria e logs', rota: '/rh-admin/logs', perfis: ['GESTOR_RH'] },
    ],
  },
];

/** Devolve apenas as seções e itens visíveis para os perfis efetivos. */
export function filtrarMenu(perfisEfetivos: Perfil[]): SecaoMenu[] {
  return MENU_LATERAL.map((secao) => ({
    ...secao,
    itens: secao.itens.filter((item) => item.perfis.some((perfil) => perfisEfetivos.includes(perfil))),
  })).filter((secao) => secao.itens.length > 0);
}
