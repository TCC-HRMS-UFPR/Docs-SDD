import { montarEquipe } from './equipe';
import { ColaboradorInstitucional, OrganogramaDados } from '../organograma/organograma-api.service';

// Formato de OrganogramaResponse, com a estrutura de departamentos do seed de demonstração.
function colaborador(
  id: number,
  nome: string,
  departamentoId: number,
  departamento: string,
): ColaboradorInstitucional {
  return {
    id,
    nomeCompleto: nome,
    cargoId: 1,
    cargo: 'Cargo',
    departamentoId,
    departamento,
    estabelecimentoId: 1,
    estabelecimento: 'Matriz Curitiba',
    empresa: 'Asgard Cloud Tecnologia Ltda.',
    centroCusto: 'CC',
    fotoVersao: null,
  };
}

function departamento(id: number, nome: string, pai: number | null, gestor: number | null) {
  return {
    id,
    nome,
    departamentoPaiId: pai,
    gestorResponsavelId: gestor,
    gestorResponsavel: null,
    estabelecimentoId: 1,
    estabelecimento: 'Matriz Curitiba',
    empresa: 'Asgard Cloud Tecnologia Ltda.',
  };
}

const ORGANOGRAMA: OrganogramaDados = {
  departamentos: [
    departamento(1, 'Diretoria', null, 1),
    departamento(2, 'Recursos Humanos', 1, 1),
    departamento(3, 'Tecnologia', 1, 4),
    departamento(4, 'Administrativo', 1, null),
    departamento(5, 'Comercial', null, 6),
  ],
  colaboradores: [
    colaborador(1, 'Helena Duarte Martins', 2, 'Recursos Humanos'),
    colaborador(2, 'Rafael Moreira Santos', 2, 'Recursos Humanos'),
    colaborador(3, 'Camila Souza Oliveira', 3, 'Tecnologia'),
    colaborador(4, 'Bruno Almeida Rocha', 3, 'Tecnologia'),
    colaborador(6, 'Lucas Ferreira Gomes', 5, 'Comercial'),
    colaborador(7, 'Mariana Costa Ribeiro', 5, 'Comercial'),
    colaborador(8, 'Pedro Lima Carvalho', 3, 'Tecnologia'),
    colaborador(10, 'Gabriel Santos Moura', 4, 'Administrativo'),
  ],
};

describe('montarEquipe', () => {
  it('lista quem está nos departamentos do gestor, sem ele mesmo', () => {
    const equipe = montarEquipe(ORGANOGRAMA, 4);

    expect(equipe.departamentos).toEqual(['Tecnologia']);
    expect(equipe.colaboradores.map((c) => c.nomeCompleto)).toEqual([
      'Camila Souza Oliveira',
      'Pedro Lima Carvalho',
    ]);
  });

  it('inclui os departamentos abaixo dos que o gestor comanda', () => {
    const equipe = montarEquipe(ORGANOGRAMA, 1);

    expect(equipe.departamentos).toEqual([
      'Diretoria',
      'Recursos Humanos',
      'Tecnologia',
      'Administrativo',
    ]);
    expect(equipe.colaboradores.map((c) => c.id)).toEqual([10, 2, 4, 3, 8]);
    expect(equipe.colaboradores.some((c) => c.departamentoId === 5)).toBe(false);
  });

  it('não devolve ninguém para quem não responde por departamento', () => {
    expect(montarEquipe(ORGANOGRAMA, 3)).toEqual({ departamentos: [], colaboradores: [] });
  });
});
