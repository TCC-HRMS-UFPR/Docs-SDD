import { EventoJornada } from './folha-pagamento.models';

const CABECALHOS_OBRIGATORIOS = ['matricula', 'colaborador', 'departamento'] as const;

const CABECALHOS: Record<string, keyof EventoJornada> = {
  matricula: 'matricula',
  cpf: 'cpf',
  colaborador: 'colaborador',
  nome: 'colaborador',
  departamento: 'departamento',
  horasnormais: 'horasNormais',
  horasextras50: 'horasExtras50',
  extra50: 'horasExtras50',
  horasextras100: 'horasExtras100',
  extra100: 'horasExtras100',
  faltasjustificadas: 'faltasJustificadas',
  faltasnaojustificadas: 'faltasNaoJustificadas',
  dsr: 'dsr',
  adicionalnoturno: 'adicionalNoturno',
};

export function importarEventosJornada(conteudo: string): EventoJornada[] {
  const linhas = conteudo.replace(/^\uFEFF/, '').split(/\r?\n/);
  while (linhas.length && !linhas.at(-1)!.trim()) linhas.pop();

  if (linhas.length < 2) {
    throw new Error('O arquivo deve conter um cabeçalho e pelo menos uma linha de dados.');
  }

  const delimitador = escolherDelimitador(linhas[0]);
  const cabecalhos = separarLinha(linhas[0], delimitador).map(normalizarCabecalho);

  const desconhecidas = cabecalhos.filter((c) => !Object.hasOwn(CABECALHOS, c));
  if (desconhecidas.length) {
    if (desconhecidas.some((c) => c.includes('atraso')))
      throw new Error(
        'Coluna de atrasos sem suporte nesta demonstração. O formato e a unidade de importação ainda não foram definidos.',
      );
    throw new Error(
      `Coluna desconhecida: ${desconhecidas.map((c) => c || '(vazia)').join(', ')}. Confira o cabeçalho da demonstração.`,
    );
  }

  const reconhecidos = cabecalhos.map((c) => CABECALHOS[c]).filter(Boolean);
  if (new Set(reconhecidos).size !== reconhecidos.length)
    throw new Error('O cabeçalho contém colunas repetidas para o mesmo campo.');

  for (const cabecalho of CABECALHOS_OBRIGATORIOS) {
    if (!cabecalhos.includes(cabecalho)) {
      throw new Error(`Cabeçalho obrigatório ausente: ${cabecalho}.`);
    }
  }

  return linhas
    .slice(1)
    .map((linha, indice) => ({ linha, numeroLinha: indice + 2 }))
    .filter(({ linha }) => linha.trim())
    .map(({ linha, numeroLinha }) => {
      const colunas = separarLinha(linha, delimitador);

      if (colunas.length !== cabecalhos.length) {
        throw new Error(`Erro na linha ${numeroLinha}: quantidade de colunas inválida.`);
      }

      const valores = valoresIniciais(numeroLinha);
      cabecalhos.forEach((cabecalho, coluna) => {
        const propriedade = CABECALHOS[cabecalho];
        const valor = colunas[coluna].trim();
        if (
          propriedade === 'matricula' ||
          propriedade === 'cpf' ||
          propriedade === 'colaborador' ||
          propriedade === 'departamento'
        ) {
          valores[propriedade] = valor;
        } else {
          valores[propriedade] = numeroNaoNegativo(valor, numeroLinha, cabecalho);
        }
      });

      if (!valores.matricula || !valores.colaborador || !valores.departamento) {
        throw new Error(
          `Erro na linha ${numeroLinha}: matrícula, colaborador e departamento são obrigatórios.`,
        );
      }

      return valores;
    });
}

function valoresIniciais(linhaOrigem: number): EventoJornada {
  return {
    linhaOrigem,
    matricula: '',
    cpf: '',
    colaborador: '',
    departamento: '',
    horasNormais: 0,
    horasExtras50: 0,
    horasExtras100: 0,
    faltasJustificadas: 0,
    faltasNaoJustificadas: 0,
    dsr: 0,
    adicionalNoturno: 0,
  };
}

function normalizarCabecalho(valor: string): string {
  return valor
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/[^a-zA-Z0-9]/g, '')
    .toLowerCase();
}

function numeroNaoNegativo(valor: string, linha: number, coluna: string): number {
  if (!valor) {
    return 0;
  }

  const numero = Number(valor.replace(',', '.'));
  if (!/^\d+(?:[.,]\d+)?$/.test(valor) || !Number.isFinite(numero) || numero < 0) {
    throw new Error(`Erro na linha ${linha}: valor inválido para ${coluna}.`);
  }
  return numero;
}

function escolherDelimitador(cabecalho: string): ',' | ';' {
  return contar(cabecalho, ';') >= contar(cabecalho, ',') ? ';' : ',';
}

function contar(valor: string, caractere: string): number {
  return [...valor].filter((item) => item === caractere).length;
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
    throw new Error('O arquivo contém aspas não finalizadas.');
  }

  colunas.push(atual);
  return colunas;
}
