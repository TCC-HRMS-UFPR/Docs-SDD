import { EntradaVariavelColaborador, VariavelMotor } from './motor-folha.models';
import { separarLinha } from './jornada-importacao';

export function importarEntradas(
  conteudo: string,
  variaveis: readonly VariavelMotor[],
): EntradaVariavelColaborador[] {
  const linhas = conteudo.replace(/^\uFEFF/, '').split(/\r?\n/);
  const delimitador = linhas[0].includes(';') ? ';' : ',';
  if (
    separarLinha(linhas[0], delimitador)
      .map((v) => v.trim().toLowerCase())
      .join(';') !== 'matricula;variavel;valor'
  )
    throw new Error('Use o cabeçalho matricula;variavel;valor.');
  const entradas = new Map<string, EntradaVariavelColaborador>();
  for (let i = 1; i < linhas.length; i++) {
    if (!linhas[i].trim()) continue;
    const colunas = separarLinha(linhas[i], delimitador).map((v) => v.trim());
    const [matricula, id, texto] = colunas;
    if (
      colunas.length !== 3 ||
      !matricula ||
      !variaveis.some((v) => v.id === id) ||
      !/^-?\d+(?:[.,]\d+)?$/.test(texto)
    )
      throw new Error(
        `Erro na linha ${i + 1}: informe matrícula, identificador de entrada habilitada e número decimal.`,
      );
    const valor = Number(texto.replace(',', '.'));
    if (!Number.isFinite(valor))
      throw new Error(`Erro na linha ${i + 1}: valor fora do limite numérico.`);
    const entrada = entradas.get(matricula) ?? {
      matricula,
      contratoId: `demo-${matricula}`,
      valores: {},
    };
    if (Object.hasOwn(entrada.valores, id))
      throw new Error(`Erro na linha ${i + 1}: entrada repetida para o contrato.`);
    entrada.valores[id] = valor;
    entradas.set(matricula, entrada);
  }
  if (!entradas.size) throw new Error('O arquivo deve conter pelo menos uma entrada.');
  return [...entradas.values()];
}
