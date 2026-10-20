export type TipoEtapa =
  'ENTRADA' | 'VARIAVEL' | 'OPERACAO' | 'EXPRESSAO' | 'PROVENTO' | 'DESCONTO' | 'RESULTADO';
export type UnidadeEtapa = 'MOEDA' | 'NUMERO';
export const ALIASES = ['a', 'b', 'c', 'd'] as const;
export type Alias = (typeof ALIASES)[number];
export const ORIGENS = [
  { id: 'salarioBase', nome: 'Salário base', unidade: 'MOEDA' },
  { id: 'horasNormais', nome: 'Horas normais', unidade: 'NUMERO' },
  { id: 'horasExtras50', nome: 'Horas extras 50%', unidade: 'NUMERO' },
  { id: 'horasExtras100', nome: 'Horas extras 100%', unidade: 'NUMERO' },
  { id: 'adicionalNoturno', nome: 'Adicional noturno (horas)', unidade: 'NUMERO' },
  { id: 'dsr', nome: 'DSR (quantidade)', unidade: 'NUMERO' },
  { id: 'faltasJustificadas', nome: 'Faltas justificadas', unidade: 'NUMERO' },
  { id: 'faltasNaoJustificadas', nome: 'Faltas não justificadas', unidade: 'NUMERO' },
] as const;
export type OrigemEtapa = (typeof ORIGENS)[number]['id'];
export type EntradasFluxo = Record<OrigemEtapa, number>;
export interface EtapaFluxo {
  id: string;
  nome: string;
  tipo: TipoEtapa;
  unidade: UnidadeEtapa;
  origem?: OrigemEtapa;
  valor?: number;
  expressao: string;
  referencias: Partial<Record<Alias, string>>;
  arredondar: boolean;
}
export interface DefinicaoFluxo {
  versao: 1;
  revisao: number;
  etapas: EtapaFluxo[];
}
export interface PosicaoEtapa {
  x: number;
  y: number;
}
export interface RascunhoFluxo {
  definicao: DefinicaoFluxo;
  posicoes: Record<string, PosicaoEtapa>;
}
export interface DiagnosticoFluxo {
  etapaId?: string;
  mensagem: string;
  nivel: 'erro' | 'aviso';
}
export interface ExecucaoFluxo {
  revisao: number;
  valores: Record<string, number>;
  diagnosticos: DiagnosticoFluxo[];
}
export interface DetalhamentoCalculo {
  versao: 1;
  entradas: EntradasFluxo;
  execucao: ExecucaoFluxo;
}
type Arvore =
  | { tipo: 'numero'; valor: number }
  | { tipo: 'ref'; alias: Alias }
  | { tipo: 'unario'; sinal: string; filho: Arvore }
  | { tipo: 'binario'; operador: string; esquerda: Arvore; direita: Arvore };

function analisar(expressao: string): { arvore: Arvore; aliases: Alias[] } {
  if (!expressao.trim() || expressao.length > 500)
    throw new Error('Use uma expressão de 1 a 500 caracteres.');
  const tokens = expressao.match(/\d+(?:\.\d+)?|[a-d]|[+*/()\-]|\S/g) ?? [];
  if (tokens.length > 128) throw new Error('A expressão excede 128 elementos.');
  let indice = 0;
  const aliases = new Set<Alias>();
  function termo(profundidade: number): Arvore {
    if (profundidade > 16) throw new Error('A expressão excede 16 níveis de agrupamento.');
    const token = tokens[indice++];
    if (token === '+' || token === '-')
      return { tipo: 'unario', sinal: token, filho: termo(profundidade + 1) };
    if (token === '(') {
      const filho = soma(profundidade + 1);
      if (tokens[indice++] !== ')') throw new Error('Feche os parênteses da expressão.');
      return filho;
    }
    if (ALIASES.includes(token as Alias)) {
      aliases.add(token as Alias);
      return { tipo: 'ref', alias: token as Alias };
    }
    if (token && /^\d+(?:\.\d+)?$/.test(token) && Number.isFinite(Number(token)))
      return { tipo: 'numero', valor: Number(token) };
    throw new Error('Use apenas números com ponto decimal, a–d, +, −, *, / e parênteses.');
  }
  function produto(profundidade: number): Arvore {
    let esquerda = termo(profundidade);
    while (tokens[indice] === '*' || tokens[indice] === '/') {
      const operador = tokens[indice++];
      esquerda = { tipo: 'binario', operador, esquerda, direita: termo(profundidade) };
    }
    return esquerda;
  }
  function soma(profundidade: number): Arvore {
    let esquerda = produto(profundidade);
    while (tokens[indice] === '+' || tokens[indice] === '-') {
      const operador = tokens[indice++];
      esquerda = { tipo: 'binario', operador, esquerda, direita: produto(profundidade) };
    }
    return esquerda;
  }
  const arvore = soma(0);
  if (indice !== tokens.length) throw new Error('Há elementos sem operador na expressão.');
  return { arvore, aliases: [...aliases] };
}
export function aliasesExpressao(expressao: string): Alias[] {
  return analisar(expressao).aliases;
}
function unidadeArvore(
  arvore: Arvore,
  referencias: Partial<Record<Alias, UnidadeEtapa>>,
): UnidadeEtapa {
  if (arvore.tipo === 'numero') return 'NUMERO';
  if (arvore.tipo === 'ref') {
    const unidade = referencias[arvore.alias];
    if (!unidade) throw new Error(`Conecte a entrada ${arvore.alias}.`);
    return unidade;
  }
  if (arvore.tipo === 'unario') return unidadeArvore(arvore.filho, referencias);
  const a = unidadeArvore(arvore.esquerda, referencias);
  const b = unidadeArvore(arvore.direita, referencias);
  if (arvore.operador === '+' || arvore.operador === '-') {
    if (a !== b) throw new Error('Soma e subtração exigem entradas da mesma unidade.');
    return a;
  }
  if (arvore.operador === '*') {
    if (a === 'MOEDA' && b === 'MOEDA') throw new Error('Não multiplique dois valores monetários.');
    return a === 'MOEDA' || b === 'MOEDA' ? 'MOEDA' : 'NUMERO';
  }
  if (a === 'NUMERO' && b === 'MOEDA')
    throw new Error('Não divida um número por um valor monetário.');
  return a === b ? 'NUMERO' : 'MOEDA';
}
function avaliar(arvore: Arvore, referencias: Partial<Record<Alias, number>>): number {
  let valor: number;
  if (arvore.tipo === 'numero') valor = arvore.valor;
  else if (arvore.tipo === 'ref') valor = referencias[arvore.alias] ?? NaN;
  else if (arvore.tipo === 'unario')
    valor = (arvore.sinal === '-' ? -1 : 1) * avaliar(arvore.filho, referencias);
  else {
    const a = avaliar(arvore.esquerda, referencias),
      b = avaliar(arvore.direita, referencias);
    if (arvore.operador === '/' && b === 0) throw new Error('Divisão por zero.');
    valor =
      arvore.operador === '+'
        ? a + b
        : arvore.operador === '-'
          ? a - b
          : arvore.operador === '*'
            ? a * b
            : a / b;
  }
  if (!Number.isFinite(valor))
    throw new Error('O cálculo produziu um valor não finito ou uma entrada indisponível.');
  return valor;
}
export function validarFluxo(definicao: DefinicaoFluxo): {
  ordem: EtapaFluxo[];
  diagnosticos: DiagnosticoFluxo[];
} {
  const diagnosticos: DiagnosticoFluxo[] = [];
  const erro = (mensagem: string, etapaId?: string) =>
    diagnosticos.push({ nivel: 'erro', mensagem, etapaId });
  if (definicao.versao !== 1 || !Number.isInteger(definicao.revisao) || definicao.revisao < 1)
    erro('Versão ou revisão de definição inválida.');
  if (!definicao.etapas.length || definicao.etapas.length > 100)
    return {
      ordem: [],
      diagnosticos: [{ nivel: 'erro', mensagem: 'O fluxo deve ter entre 1 e 100 etapas.' }],
    };
  const mapa = new Map<string, EtapaFluxo>();
  for (const etapa of definicao.etapas) {
    if (!/^[a-z][a-z0-9_]{0,63}$/.test(etapa.id) || mapa.has(etapa.id))
      erro('Identificador inválido ou repetido.', etapa.id);
    mapa.set(etapa.id, etapa);
  }
  for (const etapa of definicao.etapas) {
    try {
      if (!etapa.nome.trim() || etapa.nome.length > 100)
        throw new Error('Informe um nome com até 100 caracteres.');
      if (
        ![
          'ENTRADA',
          'VARIAVEL',
          'OPERACAO',
          'EXPRESSAO',
          'PROVENTO',
          'DESCONTO',
          'RESULTADO',
        ].includes(etapa.tipo) ||
        !['MOEDA', 'NUMERO'].includes(etapa.unidade)
      )
        throw new Error('Tipo ou unidade de etapa inválido.');
      if (['PROVENTO', 'DESCONTO', 'RESULTADO'].includes(etapa.tipo) && etapa.unidade !== 'MOEDA')
        throw new Error('Proventos, descontos e resultado devem ser monetários.');
      if (etapa.tipo === 'ENTRADA' || etapa.tipo === 'VARIAVEL') {
        if (Object.keys(etapa.referencias).length)
          throw new Error('Entradas e variáveis não recebem conexões.');
        if (
          etapa.tipo === 'ENTRADA' &&
          !ORIGENS.some((o) => o.id === etapa.origem && o.unidade === etapa.unidade)
        )
          throw new Error('Origem e unidade da entrada são incompatíveis.');
        if (etapa.tipo === 'VARIAVEL' && !Number.isFinite(etapa.valor))
          throw new Error('Informe um valor numérico finito.');
      } else {
        const expressao = analisar(etapa.expressao);
        const unidades: Partial<Record<Alias, UnidadeEtapa>> = {};
        for (const alias of expressao.aliases) {
          const origem = mapa.get(etapa.referencias[alias] ?? '');
          if (!origem) throw new Error(`Conecte a entrada ${alias} a uma etapa existente.`);
          if (origem.id === etapa.id) throw new Error('Uma etapa não pode depender de si mesma.');
          unidades[alias] = origem.unidade;
        }
        if (
          Object.keys(etapa.referencias).some(
            (alias) => !expressao.aliases.includes(alias as Alias),
          )
        )
          throw new Error('Remova as conexões que não são usadas pela expressão.');
        if (unidadeArvore(expressao.arvore, unidades) !== etapa.unidade)
          throw new Error('A unidade da expressão não corresponde à saída da etapa.');
      }
    } catch (error) {
      erro(error instanceof Error ? error.message : 'Etapa inválida.', etapa.id);
    }
  }
  const pendentes = new Map(
    definicao.etapas.map((e) => [e.id, new Set(Object.values(e.referencias))]),
  );
  const ordem: EtapaFluxo[] = [];
  const fila = definicao.etapas.filter((e) => !pendentes.get(e.id)?.size);
  for (let i = 0; i < fila.length; i++) {
    const atual = fila[i];
    ordem.push(atual);
    for (const etapa of definicao.etapas) {
      const refs = pendentes.get(etapa.id)!;
      if (refs.delete(atual.id) && !refs.size) fila.push(etapa);
    }
  }
  if (ordem.length !== definicao.etapas.length)
    erro('Há um ciclo ou uma referência ausente. Desconecte as etapas envolvidas.');
  const resultados = definicao.etapas.filter((e) => e.tipo === 'RESULTADO');
  if (resultados.length !== 1) erro('Mantenha exatamente uma etapa de resultado.');
  if (resultados.length === 1) {
    const visitados = new Set<string>();
    const visitar = (id: string) => {
      if (visitados.has(id)) return;
      visitados.add(id);
      Object.values(mapa.get(id)?.referencias ?? {}).forEach(visitar);
    };
    visitar(resultados[0].id);
    if (visitados.size === 1) erro('Conecte o resultado a uma etapa do fluxo.', resultados[0].id);
    for (const etapa of definicao.etapas)
      if (!visitados.has(etapa.id))
        diagnosticos.push({
          nivel: 'aviso',
          etapaId: etapa.id,
          mensagem: 'Esta etapa não participa do resultado.',
        });
  }
  return { ordem, diagnosticos };
}
export function executarFluxo(definicao: DefinicaoFluxo, entradas: EntradasFluxo): ExecucaoFluxo {
  const { ordem, diagnosticos } = validarFluxo(definicao);
  const valores: Record<string, number> = {};
  if (diagnosticos.some((d) => d.nivel === 'erro'))
    return { revisao: definicao.revisao, valores, diagnosticos };
  for (const etapa of ordem) {
    try {
      let valor =
        etapa.tipo === 'ENTRADA'
          ? entradas[etapa.origem!]
          : etapa.tipo === 'VARIAVEL'
            ? etapa.valor!
            : avaliar(
                analisar(etapa.expressao).arvore,
                Object.fromEntries(
                  Object.entries(etapa.referencias).map(([alias, id]) => [alias, valores[id]]),
                ),
              );
      if (!Number.isFinite(valor)) throw new Error('Entrada numérica indisponível.');
      if (etapa.arredondar) valor = Math.round(valor * 100) / 100;
      if (!Number.isFinite(valor)) throw new Error('Arredondamento fora do limite numérico.');
      valores[etapa.id] = valor;
    } catch (error) {
      diagnosticos.push({
        nivel: 'erro',
        etapaId: etapa.id,
        mensagem: error instanceof Error ? error.message : 'Não foi possível calcular a etapa.',
      });
      return { revisao: definicao.revisao, valores: {}, diagnosticos };
    }
  }
  return { revisao: definicao.revisao, valores, diagnosticos };
}
export function definicaoDemonstracao(): DefinicaoFluxo {
  const entrada = (id: string, origem: OrigemEtapa): EtapaFluxo => {
    const campo = ORIGENS.find((o) => o.id === origem)!;
    return {
      id,
      nome: campo.nome,
      tipo: 'ENTRADA',
      unidade: campo.unidade,
      origem,
      expressao: '',
      referencias: {},
      arredondar: false,
    };
  };
  const calculo = (
    id: string,
    nome: string,
    tipo: TipoEtapa,
    expressao: string,
    referencias: EtapaFluxo['referencias'],
    unidade: UnidadeEtapa = 'MOEDA',
    arredondar = false,
  ): EtapaFluxo => ({ id, nome, tipo, expressao, referencias, unidade, arredondar });
  return {
    versao: 1,
    revisao: 1,
    etapas: [
      entrada('salario', 'salarioBase'),
      entrada('extras_50', 'horasExtras50'),
      entrada('extras_100', 'horasExtras100'),
      entrada('noturno', 'adicionalNoturno'),
      entrada('dsr', 'dsr'),
      entrada('faltas_dias', 'faltasNaoJustificadas'),
      calculo('valor_hora', 'Valor da hora (exemplo)', 'OPERACAO', 'a / 220', { a: 'salario' }),
      calculo(
        'horas_ponderadas',
        'Jornada ponderada (exemplo)',
        'EXPRESSAO',
        'a * 1.5 + b * 2 + c * 0.2 + d',
        { a: 'extras_50', b: 'extras_100', c: 'noturno', d: 'dsr' },
        'NUMERO',
      ),
      calculo('variaveis', 'Proventos variáveis (exemplo)', 'PROVENTO', 'a * b', {
        a: 'valor_hora',
        b: 'horas_ponderadas',
      }),
      calculo('desconto_faltas', 'Faltas (exemplo)', 'DESCONTO', 'a / 30 * b', {
        a: 'salario',
        b: 'faltas_dias',
      }),
      calculo(
        'proventos',
        'Total de proventos',
        'PROVENTO',
        'a + b',
        { a: 'salario', b: 'variaveis' },
        'MOEDA',
        true,
      ),
      calculo(
        'descontos',
        'Total de descontos (exemplo)',
        'DESCONTO',
        'a * 0.09 + b',
        { a: 'proventos', b: 'desconto_faltas' },
        'MOEDA',
        true,
      ),
      calculo(
        'liquido',
        'Líquido',
        'RESULTADO',
        'a - b',
        { a: 'proventos', b: 'descontos' },
        'MOEDA',
        true,
      ),
    ],
  };
}
export function organizarFluxo(definicao: DefinicaoFluxo): Record<string, PosicaoEtapa> {
  const profundidades = new Map<string, number>(),
    contagens = new Map<number, number>();
  const posicoes: Record<string, PosicaoEtapa> = {};
  const { ordem } = validarFluxo(definicao);
  for (const etapa of [...ordem, ...definicao.etapas.filter((e) => !ordem.includes(e))]) {
    const nivel = Math.max(
      0,
      ...Object.values(etapa.referencias).map((id) => (profundidades.get(id) ?? -1) + 1),
    );
    const linha = contagens.get(nivel) ?? 0;
    profundidades.set(etapa.id, nivel);
    contagens.set(nivel, linha + 1);
    posicoes[etapa.id] = { x: nivel * 290, y: linha * 170 };
  }
  return posicoes;
}
