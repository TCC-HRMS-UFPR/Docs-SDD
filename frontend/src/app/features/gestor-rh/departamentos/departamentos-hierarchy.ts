import { Departamento, TipoDepartamento } from './departamentos.models';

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
