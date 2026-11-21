// Editor de tabela: faixas como INSS e IRRF existem só aqui. O backend guarda apenas a expressão,
// um ternário encadeado; ao reabrir, a tabela é reconhecida pelo formato da própria expressão (sem flag).
//
// Formato gerado e reconhecido (o mesmo do seed de demonstração):
//   [#FATOR * (] #BASE <= L1 ? R1 : (#BASE <= L2 ? R2 : (... : Rn)) [)]
// onde cada resultado R é um número fixo ou "#BASE * aliquota", com "- deducao" ou "+ valor" opcional.

export type TipoFaixa = 'PERCENTUAL' | 'FIXO';

export interface FaixaTabela {
  /** Limite superior da faixa (inclusivo); null na última, que vale "acima". */
  limite: number | null;
  tipo: TipoFaixa;
  /** Fração (0.075 = 7,5%), só em PERCENTUAL. */
  aliquota: number;
  /** Subtraída do resultado em PERCENTUAL (parcela a deduzir); negativa soma. */
  deducao: number;
  /** Resultado da faixa em FIXO. */
  valor: number;
}

export interface TabelaExpressao {
  base: string;
  /** Variável que multiplica a tabela inteira (ex.: CONTRIBUI_INSS); null se não houver. */
  fator: string | null;
  faixas: FaixaTabela[];
}

/** Monta o ternário. Exige ao menos duas faixas, limites crescentes e a última sem limite. */
export function gerarExpressaoTabela(tabela: TabelaExpressao): string {
  const problema = validarTabela(tabela);
  if (problema) {
    throw new Error(problema);
  }
  const base = `#${tabela.base}`;
  const resultado = (faixa: FaixaTabela): string => {
    if (faixa.tipo === 'FIXO') {
      return numero(faixa.valor);
    }
    const produto = `${base} * ${numero(faixa.aliquota)}`;
    if (faixa.deducao > 0) {
      return `${produto} - ${numero(faixa.deducao)}`;
    }
    return faixa.deducao < 0 ? `${produto} + ${numero(-faixa.deducao)}` : produto;
  };
  const faixas = tabela.faixas;
  let expressao = resultado(faixas[faixas.length - 1]);
  for (let indice = faixas.length - 2; indice >= 0; indice -= 1) {
    const ramo = `${base} <= ${numero(faixas[indice].limite!)} ? ${resultado(faixas[indice])} : `;
    expressao = indice === faixas.length - 2 ? ramo + expressao : `${ramo}(${expressao})`;
  }
  return tabela.fator ? `#${tabela.fator} * (${expressao})` : expressao;
}

export function validarTabela(tabela: TabelaExpressao): string | null {
  const faixas = tabela.faixas;
  if (!tabela.base) {
    return 'Escolha a variável base da tabela.';
  }
  if (faixas.length < 2) {
    return 'A tabela precisa de pelo menos duas faixas.';
  }
  for (let indice = 0; indice < faixas.length; indice += 1) {
    const faixa = faixas[indice];
    const ultima = indice === faixas.length - 1;
    if (!ultima && (faixa.limite === null || !Number.isFinite(faixa.limite))) {
      return `Informe o limite da faixa ${indice + 1}.`;
    }
    if (!ultima && indice > 0 && faixa.limite! <= faixas[indice - 1].limite!) {
      return `O limite da faixa ${indice + 1} deve ser maior que o da faixa ${indice}.`;
    }
    const valores = faixa.tipo === 'FIXO' ? [faixa.valor] : [faixa.aliquota, faixa.deducao];
    if (valores.some((valor) => !Number.isFinite(valor))) {
      return `Preencha os valores da faixa ${indice + 1}.`;
    }
  }
  return null;
}

/** Reconhece uma expressão no formato do editor; null se ela não for uma tabela. */
export function lerExpressaoTabela(expressao: string): TabelaExpressao | null {
  const tokens = tokenizar(expressao);
  if (!tokens) {
    return null;
  }
  let posicao = 0;
  const proximo = () => tokens[posicao];
  const consumir = (esperado?: string): string | null => {
    const token = tokens[posicao];
    if (token === undefined || (esperado !== undefined && token !== esperado)) {
      return null;
    }
    posicao += 1;
    return token;
  };

  let fator: string | null = null;
  if (ehVariavel(tokens[0]) && tokens[1] === '*' && tokens[2] === '(' && tokens[3] !== undefined) {
    if (ehVariavel(tokens[3]) && tokens[4] === '<=') {
      fator = tokens[0].slice(1);
      posicao = 3;
    }
  }
  const primeira = proximo();
  if (!ehVariavel(primeira)) {
    return null;
  }
  const base = primeira.slice(1);
  const faixas: FaixaTabela[] = [];

  const lerResultado = (limite: number | null): FaixaTabela | null => {
    const token = consumir();
    if (token === null) {
      return null;
    }
    if (ehNumero(token)) {
      return { limite, tipo: 'FIXO', aliquota: 0, deducao: 0, valor: Number(token) };
    }
    if (token !== `#${base}` || consumir('*') === null) {
      return null;
    }
    const aliquota = consumir();
    if (aliquota === null || !ehNumero(aliquota)) {
      return null;
    }
    let deducao = 0;
    if (proximo() === '-' || proximo() === '+') {
      const sinal = consumir();
      const valor = consumir();
      if (valor === null || !ehNumero(valor)) {
        return null;
      }
      deducao = sinal === '-' ? Number(valor) : -Number(valor);
    }
    return { limite, tipo: 'PERCENTUAL', aliquota: Number(aliquota), deducao, valor: 0 };
  };

  const lerCadeia = (): boolean => {
    if (consumir(`#${base}`) === null || consumir('<=') === null) {
      return false;
    }
    const limite = consumir();
    if (limite === null || !ehNumero(limite) || consumir('?') === null) {
      return false;
    }
    const faixa = lerResultado(Number(limite));
    if (!faixa || consumir(':') === null) {
      return false;
    }
    faixas.push(faixa);
    if (proximo() === '(') {
      consumir('(');
      return lerCadeia() && consumir(')') !== null;
    }
    const ultima = lerResultado(null);
    if (!ultima) {
      return false;
    }
    faixas.push(ultima);
    return true;
  };

  if (!lerCadeia()) {
    return null;
  }
  if (fator !== null && consumir(')') === null) {
    return null;
  }
  return posicao === tokens.length ? { base, fator, faixas } : null;
}

/** Número sem ruído de ponto flutuante (0.14000000000000001 → "0.14"). */
export function numero(valor: number): string {
  return String(Number(valor.toFixed(8)));
}

function tokenizar(expressao: string): string[] | null {
  const tokens: string[] = [];
  const padrao = /\s*(#[A-Z][A-Z0-9_]*|\d+(?:\.\d+)?|<=|[?:()*+-])/y;
  const texto = expressao.trim();
  while (padrao.lastIndex < texto.length) {
    const encontrado = padrao.exec(texto);
    if (!encontrado) {
      return null;
    }
    tokens.push(encontrado[1]);
  }
  return tokens;
}

function ehVariavel(token: string | undefined): token is string {
  return token !== undefined && token.startsWith('#');
}

function ehNumero(token: string): boolean {
  return /^\d+(?:\.\d+)?$/.test(token);
}
