import { Departamento, DepartamentoFormValue, TipoDepartamento } from './departamentos.models';

export function identificarTipoDepartamento(
  registro: Departamento,
  registros: Departamento[],
): TipoDepartamento | null {
  if (registro.departamentoPaiId === null) {
    return 'DIRETORIA';
  }

  const pai = registros.find((item) => item.id === registro.departamentoPaiId);
  if (!pai) {
    return null;
  }
  if (pai.departamentoPaiId === null) {
    return 'GERENCIA';
  }

  const avo = registros.find((item) => item.id === pai.departamentoPaiId);
  return avo?.departamentoPaiId === null ? 'COORDENACAO' : null;
}

export function normalizarDepartamento(
  tipo: TipoDepartamento,
  value: DepartamentoFormValue,
  registros: Departamento[],
): Omit<Departamento, 'id'> {
  const nomeDepartamento = value.nomeDepartamento.trim();
  const centroCusto = value.centroCusto.trim();

  if (!nomeDepartamento || !centroCusto || value.estabelecimentoId === null) {
    throw new Error('Preencha os campos obrigatórios.');
  }

  if (tipo === 'DIRETORIA') {
    return {
      nomeDepartamento,
      centroCusto,
      estabelecimentoId: value.estabelecimentoId,
      departamentoPaiId: null,
      gestorResponsavelId: value.gestorResponsavelId,
    };
  }

  const pai = registros.find((registro) => registro.id === value.departamentoPaiId);
  const tipoPaiEsperado: TipoDepartamento = tipo === 'GERENCIA' ? 'DIRETORIA' : 'GERENCIA';
  if (!pai || identificarTipoDepartamento(pai, registros) !== tipoPaiEsperado) {
    throw new Error(
      `Selecione uma ${tipoPaiEsperado === 'DIRETORIA' ? 'diretoria' : 'gerência'} válida.`,
    );
  }
  if (pai.estabelecimentoId !== value.estabelecimentoId) {
    throw new Error('O departamento pai deve pertencer ao mesmo estabelecimento.');
  }

  return {
    nomeDepartamento,
    centroCusto,
    estabelecimentoId: value.estabelecimentoId,
    departamentoPaiId: pai.id,
    gestorResponsavelId: value.gestorResponsavelId,
  };
}
