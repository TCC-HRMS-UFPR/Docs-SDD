import { Perfil } from '../auth/roles';

export interface ItemMenu {
  rotulo: string;
  rota: string;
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
      {
        rotulo: 'Página inicial',
        rota: '/dashboard',
        perfis: ['FUNCIONARIO', 'GESTOR', 'FUNCIONARIO_RH', 'GESTOR_RH'],
      },
      {
        rotulo: 'Meus holerites',
        rota: '/holerites',
        perfis: ['FUNCIONARIO', 'GESTOR', 'FUNCIONARIO_RH', 'GESTOR_RH'],
      },
      {
        rotulo: 'Organograma',
        rota: '/organograma',
        perfis: ['FUNCIONARIO', 'GESTOR', 'FUNCIONARIO_RH', 'GESTOR_RH'],
      },
      {
        rotulo: 'Segurança da conta',
        rota: '/trocar-senha',
        perfis: ['FUNCIONARIO', 'GESTOR', 'FUNCIONARIO_RH', 'GESTOR_RH'],
      },
    ],
  },
  {
    titulo: 'Gestão',
    itens: [{ rotulo: 'Minha equipe', rota: '/equipe', perfis: ['GESTOR'] }],
  },
  {
    titulo: 'Operações RH',
    itens: [
      { rotulo: 'Admissões', rota: '/rh/admissoes/nova', perfis: ['FUNCIONARIO_RH', 'GESTOR_RH'] },
      { rotulo: 'Colaboradores', rota: '/funcionario', perfis: ['FUNCIONARIO_RH', 'GESTOR_RH'] },
      {
        rotulo: 'Folha de pagamento',
        rota: '/funcionario-rh/folha',
        perfis: ['FUNCIONARIO_RH', 'GESTOR_RH'],
      },
    ],
  },
  {
    titulo: 'Gestão RH',
    itens: [
      { rotulo: 'Motor de cálculo', rota: '/gestor-rh/motor-folha', perfis: ['GESTOR_RH'] },
      { rotulo: 'Permissões', rota: '/gestor-rh/permissoes', perfis: ['GESTOR_RH'] },
      { rotulo: 'Trilha de auditoria', rota: '/gestor-rh/auditoria', perfis: ['GESTOR_RH'] },
      { rotulo: 'Empresa', rota: '/gestor-rh/empresa', perfis: ['GESTOR_RH'] },
      { rotulo: 'Cargos', rota: '/gestor-rh/cargos', perfis: ['GESTOR_RH'] },
      { rotulo: 'Jornadas', rota: '/gestor-rh/jornadas', perfis: ['GESTOR_RH'] },
      { rotulo: 'Departamentos', rota: '/gestor-rh/departamentos', perfis: ['GESTOR_RH'] },
      { rotulo: 'Estabelecimentos', rota: '/gestor-rh/estabelecimentos', perfis: ['GESTOR_RH'] },
    ],
  },
];

export function filtrarMenu(perfisEfetivos: Perfil[]): SecaoMenu[] {
  return MENU_LATERAL.map((secao) => ({
    ...secao,
    itens: secao.itens.filter((item) =>
      item.perfis.some((perfil) => perfisEfetivos.includes(perfil)),
    ),
  })).filter((secao) => secao.itens.length > 0);
}
