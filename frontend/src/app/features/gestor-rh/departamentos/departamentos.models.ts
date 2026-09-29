export type TipoDepartamento = 'DIRETORIA' | 'GERENCIA' | 'COORDENACAO';

/** Mesmo formato exposto atualmente por DepartamentoDTO. */
export interface Departamento {
  id: number;
  nomeDepartamento: string;
  centroCusto: string;
  estabelecimentoId: number;
  departamentoPaiId: number | null;
  gestorResponsavelId: number | null;
}

export interface DepartamentoFormValue {
  nomeDepartamento: string;
  centroCusto: string;
  estabelecimentoId: number | null;
  departamentoPaiId: number | null;
  gestorResponsavelId: number | null;
}

export interface EstabelecimentoOpcao {
  id: number;
  nome: string;
}

export interface GestorOpcao {
  id: number;
  nome: string;
}

export interface DepartamentoPaiOpcao {
  id: number;
  nome: string;
  estabelecimentoId: number;
}

export interface DepartamentoLinha {
  id: number;
  nomeDepartamento: string;
  centroCusto: string;
  nomeEstabelecimento: string;
  nomeGestorResponsavel: string;
  nomeDepartamentoPai: string | null;
}

export interface ConfiguracaoDepartamentoCrud {
  tipo: TipoDepartamento;
  titulo: string;
  subtitulo: string;
  rotuloNovo: string;
  rotuloEntidade: string;
  rotuloPai: string | null;
  paiObrigatorio: boolean;
}

export function montarDepartamentoLinha(
  departamento: Departamento,
  estabelecimentos: EstabelecimentoOpcao[],
  gestores: GestorOpcao[],
  pais: DepartamentoPaiOpcao[],
): DepartamentoLinha {
  const estabelecimento = estabelecimentos.find(
    (opcao) => opcao.id === departamento.estabelecimentoId,
  );
  const gestor = gestores.find((opcao) => opcao.id === departamento.gestorResponsavelId);
  const pai = pais.find((opcao) => opcao.id === departamento.departamentoPaiId);

  return {
    id: departamento.id,
    nomeDepartamento: departamento.nomeDepartamento,
    centroCusto: departamento.centroCusto,
    nomeEstabelecimento: estabelecimento?.nome ?? '-',
    nomeGestorResponsavel: gestor?.nome ?? '-',
    nomeDepartamentoPai: pai?.nome ?? null,
  };
}
