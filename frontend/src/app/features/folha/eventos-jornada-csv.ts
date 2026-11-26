import { EntradaColaboradorRequest, VariavelResponse } from './folha-api.models';

// Importação de eventos de jornada em CSV "largo": uma linha por matrícula e uma coluna por variável
// ENTRADA ativa do fluxo. O arquivo é lido aqui e vai ao backend como JSON.
//
// - Entrada opcional com 0 ou vazia é omitida: o backend já trata ausente como 0.
// - Entrada obrigatória é sempre enviada, inclusive com 0; célula vazia é recusada na própria linha.
// - Coluna que não é ENTRADA ativa, matrícula repetida e valor negativo ou com mais de 2 casas são
//   recusados antes de chamar a API, com o número da linha.
// - O arquivo precisa ter todas as matrículas ativas: um envio parcial é recusado.

export const COLUNA_MATRICULA = 'matricula';

export interface ErroImportacao {
  /** Linha do arquivo (1 = cabeçalho); ausente quando o erro é do arquivo inteiro. */
  linha?: number;
  mensagem: string;
}

export interface LinhaImportada {
  linha: number;
  matricula: string;
  /** Valores lidos, por variável; `null` = célula vazia. */
  valores: Record<string, number | null>;
}

export interface ResultadoImportacao {
  colunas: string[];
  linhas: LinhaImportada[];
  erros: ErroImportacao[];
  /** Corpo do upload; vazio quando há erros. */
  itens: EntradaColaboradorRequest[];
}

const NUMERO = /^\d{1,17}(?:[.,]\d+)?$/;

export function importarEventosJornada(
  conteudo: string,
  variaveis: readonly VariavelResponse[],
  matriculasAtivas: readonly string[] = [],
): ResultadoImportacao {
  const erros: ErroImportacao[] = [];
  const linhasArquivo = conteudo.replace(/^\uFEFF/, '').split(/\r?\n/);
  while (linhasArquivo.length && !linhasArquivo.at(-1)!.trim()) {
    linhasArquivo.pop();
  }
  if (linhasArquivo.length < 2) {
    return falha([
      { linha: 1, mensagem: 'O arquivo precisa de um cabeçalho e de ao menos uma linha.' },
    ]);
  }

  const entradas = new Map(
    variaveis.filter((variavel) => variavel.tipo === 'ENTRADA').map((v) => [v.nome, v]),
  );
  const outras = new Map(variaveis.filter((v) => v.tipo !== 'ENTRADA').map((v) => [v.nome, v]));
  const delimitador = escolherDelimitador(linhasArquivo[0]);

  let cabecalho: string[];
  try {
    cabecalho = separarLinha(linhasArquivo[0], delimitador).map((coluna) => coluna.trim());
  } catch (erro) {
    return falha([{ linha: 1, mensagem: (erro as Error).message }]);
  }

  if (cabecalho[0]?.toLowerCase() !== COLUNA_MATRICULA) {
    erros.push({ linha: 1, mensagem: 'A primeira coluna deve ser "matricula".' });
  }
  const colunas = cabecalho.slice(1);
  const vistas = new Set<string>();
  for (const coluna of colunas) {
    if (vistas.has(coluna)) {
      erros.push({
        linha: 1,
        mensagem: `A coluna ${coluna || '(vazia)'} aparece mais de uma vez.`,
      });
    }
    vistas.add(coluna);
    if (!entradas.has(coluna)) {
      erros.push({ linha: 1, mensagem: motivoColunaRecusada(coluna, outras.get(coluna)) });
    }
  }
  for (const obrigatoria of [...entradas.values()].filter((v) => v.flagObrigatoria)) {
    if (!vistas.has(obrigatoria.nome)) {
      erros.push({
        linha: 1,
        mensagem: `Falta a coluna ${obrigatoria.nome}, que é obrigatória.`,
      });
    }
  }
  if (erros.length) {
    return falha(erros);
  }

  const linhas: LinhaImportada[] = [];
  const matriculas = new Map<string, number>();
  linhasArquivo.forEach((texto, indice) => {
    const numeroLinha = indice + 1;
    if (indice === 0 || !texto.trim()) {
      return;
    }
    let celulas: string[];
    try {
      celulas = separarLinha(texto, delimitador).map((celula) => celula.trim());
    } catch (erro) {
      erros.push({ linha: numeroLinha, mensagem: (erro as Error).message });
      return;
    }
    if (celulas.length !== cabecalho.length) {
      erros.push({
        linha: numeroLinha,
        mensagem: `Esperava ${cabecalho.length} colunas e encontrou ${celulas.length}.`,
      });
      return;
    }
    const matricula = celulas[0];
    if (!matricula) {
      erros.push({ linha: numeroLinha, mensagem: 'A matrícula está vazia.' });
      return;
    }
    const anterior = matriculas.get(matricula);
    if (anterior !== undefined) {
      erros.push({
        linha: numeroLinha,
        mensagem: `A matrícula ${matricula} já apareceu na linha ${anterior}.`,
      });
      return;
    }
    matriculas.set(matricula, numeroLinha);

    const valores: Record<string, number | null> = {};
    colunas.forEach((coluna, posicao) => {
      const celula = celulas[posicao + 1];
      const variavel = entradas.get(coluna)!;
      if (!celula) {
        valores[coluna] = null;
        if (variavel.flagObrigatoria) {
          erros.push({
            linha: numeroLinha,
            mensagem: `${coluna} é obrigatória e está vazia (use 0 se não houver evento).`,
          });
        }
        return;
      }
      const valor = lerValor(celula);
      if (typeof valor === 'string') {
        erros.push({ linha: numeroLinha, mensagem: `${coluna}: ${valor}` });
        return;
      }
      valores[coluna] = valor;
    });
    linhas.push({ linha: numeroLinha, matricula, valores });
  });

  if (!linhas.length && !erros.length) {
    erros.push({ linha: 2, mensagem: 'O arquivo não tem nenhuma matrícula.' });
  }
  const faltando = matriculasAtivas.filter((matricula) => !matriculas.has(matricula));
  if (faltando.length) {
    erros.push({
      mensagem:
        `Faltam ${faltando.length} ${faltando.length === 1 ? 'matrícula ativa' : 'matrículas ativas'}` +
        ` (o arquivo deve ter todos os colaboradores): ${faltando.join(', ')}.`,
    });
  }
  if (erros.length) {
    return { colunas, linhas, erros, itens: [] };
  }
  return { colunas, linhas, erros, itens: linhas.map((linha) => item(linha, entradas)) };
}

/** Modelo de CSV: cabeçalho com as variáveis ENTRADA e uma linha vazia por matrícula ativa. */
export function modeloCsv(
  variaveis: readonly VariavelResponse[],
  matriculasAtivas: readonly string[] = [],
): string {
  const nomes = variaveis.filter((v) => v.tipo === 'ENTRADA').map((v) => v.nome);
  const vazias = ';'.repeat(nomes.length);
  return [[COLUNA_MATRICULA, ...nomes].join(';'), ...matriculasAtivas.map((m) => m + vazias)]
    .map((linha) => linha + '\r\n')
    .join('');
}

function item(
  linha: LinhaImportada,
  entradas: ReadonlyMap<string, VariavelResponse>,
): EntradaColaboradorRequest {
  const valores: Record<string, number> = {};
  for (const [nome, valor] of Object.entries(linha.valores)) {
    const obrigatoria = entradas.get(nome)?.flagObrigatoria;
    if (obrigatoria) {
      valores[nome] = valor ?? 0;
    } else if (valor) {
      valores[nome] = valor;
    }
  }
  return { matricula: linha.matricula, entradas: valores };
}

function motivoColunaRecusada(coluna: string, variavel: VariavelResponse | undefined): string {
  if (!coluna) {
    return 'Há uma coluna sem nome no cabeçalho.';
  }
  if (!variavel) {
    return `A coluna ${coluna} não é uma entrada ativa do fluxo.`;
  }
  if (variavel.tipo === 'CONTRATUAL') {
    return `${coluna} é um valor do contrato; altere-o na configuração da folha do colaborador.`;
  }
  return `${coluna} é calculada pelo motor e não pode vir no arquivo.`;
}

/** Número com até 2 casas, vírgula ou ponto decimal; mensagem de erro se inválido. */
function lerValor(celula: string): number | string {
  const texto = celula.replace(/\s/g, '');
  if (texto.startsWith('-')) {
    return 'valor negativo não é aceito.';
  }
  if (!NUMERO.test(texto)) {
    return `"${celula}" não é um número válido.`;
  }
  const [, decimais = ''] = texto.split(/[.,]/);
  if (decimais.length > 2) {
    return 'use no máximo 2 casas decimais.';
  }
  return Number(texto.replace(',', '.'));
}

function falha(erros: ErroImportacao[]): ResultadoImportacao {
  return { colunas: [], linhas: [], erros, itens: [] };
}

function escolherDelimitador(cabecalho: string): ',' | ';' {
  const contar = (caractere: string) => [...cabecalho].filter((c) => c === caractere).length;
  return contar(';') >= contar(',') ? ';' : ',';
}

export function separarLinha(linha: string, delimitador: ',' | ';'): string[] {
  const colunas: string[] = [];
  let atual = '';
  let entreAspas = false;
  for (let indice = 0; indice < linha.length; indice += 1) {
    const caractere = linha[indice];
    if (caractere === '"') {
      if (entreAspas && linha[indice + 1] === '"') {
        atual += '"';
        indice += 1;
      } else {
        entreAspas = !entreAspas;
      }
    } else if (caractere === delimitador && !entreAspas) {
      colunas.push(atual);
      atual = '';
    } else {
      atual += caractere;
    }
  }
  if (entreAspas) {
    throw new Error('Há aspas sem fechamento.');
  }
  colunas.push(atual);
  return colunas;
}
