// Formatos da API da folha (backend modulo/folha_pagamento/DTO). Valores monetários chegam como número.

export const FLUXO_FOLHA = 'FOLHA_PAGAMENTO';

export type Mes =
  | 'JANEIRO'
  | 'FEVEREIRO'
  | 'MARCO'
  | 'ABRIL'
  | 'MAIO'
  | 'JUNHO'
  | 'JULHO'
  | 'AGOSTO'
  | 'SETEMBRO'
  | 'OUTUBRO'
  | 'NOVEMBRO'
  | 'DEZEMBRO';

export const MESES: readonly Mes[] = [
  'JANEIRO',
  'FEVEREIRO',
  'MARCO',
  'ABRIL',
  'MAIO',
  'JUNHO',
  'JULHO',
  'AGOSTO',
  'SETEMBRO',
  'OUTUBRO',
  'NOVEMBRO',
  'DEZEMBRO',
];

export type TipoCompetencia = 'ORDINARIA';
export type StatusCompetencia = 'ABERTA' | 'CALCULADA' | 'FECHADA' | 'PUBLICADA';
export type StatusUpload = 'CALCULANDO' | 'CALCULADO' | 'FALHO';
export type TipoVariavel = 'CONTRATUAL' | 'CALCULO_CONTRATUAL' | 'ENTRADA' | 'CALCULO';
export type TipoRubrica = 'PROVENTO' | 'DESCONTO' | 'INFORMATIVO';

export interface CompetenciaResponse {
  ano: number;
  mes: Mes;
  tipo: TipoCompetencia;
  status: StatusCompetencia;
  totalBrutoCalculado: number | null;
  totalContratosCalculados: number | null;
  idUploadUtilizado: number | null;
}

export interface CompetenciaRequest {
  ano: number;
  mes: Mes;
}

export interface UploadResponse {
  id: number;
  horario: string;
  idColaboradorResponsavel: number;
  nomeResponsavel: string;
  status: StatusUpload;
  mensagemFalha: string | null;
  contratosAusentes: string[];
}

export interface EntradaColaboradorRequest {
  matricula: string;
  entradas: Record<string, number>;
}

export type EntradaColaboradorResponse = EntradaColaboradorRequest;

export interface UploadDetalheResponse {
  upload: UploadResponse;
  entradasColaborador: EntradaColaboradorResponse[];
}

export interface ValorCalculadoResponse {
  variavel: string;
  valor: number;
}

export interface FolhaPagamentoResponse {
  matricula: string;
  proventos: ValorCalculadoResponse[];
  descontos: ValorCalculadoResponse[];
  informativos: ValorCalculadoResponse[];
  valoresNaoRubrica: ValorCalculadoResponse[];
  totalProventos: number;
  totalDescontos: number;
  salarioLiquido: number;
}

export interface VariavelResponse {
  id: number;
  nome: string;
  tipo: TipoVariavel;
  tipoRubrica: TipoRubrica | null;
  flagObrigatoria: boolean;
  expressao: string | null;
}

/** Corpo do POST/PUT de variável (VariavelRequest no backend). */
export interface VariavelRequest {
  nome: string;
  tipo: TipoVariavel;
  tipoRubrica: TipoRubrica | null;
  flagObrigatoria: boolean;
  expressao: string | null;
}

export interface MinhaCompetenciaResponse {
  ano: number;
  mes: Mes;
}

/** Caminho `AAAA-MM` usado pela API para identificar a competência. */
export function anoMes(competencia: { ano: number; mes: Mes }): string {
  return `${competencia.ano}-${String(MESES.indexOf(competencia.mes) + 1).padStart(2, '0')}`;
}

/** Lê o `AAAA-MM` da rota; `null` se não for uma competência válida. */
export function lerAnoMes(texto: string | null): { ano: number; mes: Mes } | null {
  const partes = /^(\d{4})-(\d{2})$/.exec(texto ?? '');
  if (!partes) {
    return null;
  }
  const mes = MESES[Number(partes[2]) - 1];
  return mes ? { ano: Number(partes[1]), mes } : null;
}

const NOMES_MES = [
  'Janeiro',
  'Fevereiro',
  'Março',
  'Abril',
  'Maio',
  'Junho',
  'Julho',
  'Agosto',
  'Setembro',
  'Outubro',
  'Novembro',
  'Dezembro',
];

export function rotuloCompetencia(competencia: { ano: number; mes: Mes }): string {
  return `${NOMES_MES[MESES.indexOf(competencia.mes)]}/${competencia.ano}`;
}

export function rotuloMes(mes: Mes): string {
  return NOMES_MES[MESES.indexOf(mes)];
}

export const ROTULO_STATUS_COMPETENCIA: Record<StatusCompetencia, string> = {
  ABERTA: 'Aberta',
  CALCULADA: 'Calculada',
  FECHADA: 'Fechada',
  PUBLICADA: 'Publicada',
};

export const ROTULO_STATUS_UPLOAD: Record<StatusUpload, string> = {
  CALCULANDO: 'Calculando',
  CALCULADO: 'Calculado',
  FALHO: 'Falhou',
};

export type Severidade = 'success' | 'info' | 'warn' | 'danger' | 'secondary';

export function severidadeCompetencia(status: StatusCompetencia): Severidade {
  return { ABERTA: 'info', CALCULADA: 'warn', FECHADA: 'secondary', PUBLICADA: 'success' }[
    status
  ] as Severidade;
}

export function severidadeUpload(status: StatusUpload): Severidade {
  return { CALCULANDO: 'info', CALCULADO: 'success', FALHO: 'danger' }[status] as Severidade;
}

const MOEDA = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });

export function formatarMoeda(valor: number | null | undefined): string {
  return valor === null || valor === undefined ? '—' : MOEDA.format(valor);
}

/** Mensagem do Problem Details do backend, ou uma mensagem genérica sem detalhes internos. */
export function mensagemDaApi(erro: unknown, padrao: string): string {
  const resposta = erro as { status?: number; error?: { detail?: unknown } } | null;
  if (resposta?.status === 401 || resposta?.status === 403) {
    return 'Seu perfil não tem permissão para esta operação.';
  }
  const detalhe = resposta?.error?.detail;
  return typeof detalhe === 'string' && detalhe.trim() ? detalhe : padrao;
}

export function rotuloStatusCompetencia(status: StatusCompetencia): string {
  return ROTULO_STATUS_COMPETENCIA[status];
}

export function rotuloStatusUpload(status: StatusUpload): string {
  return ROTULO_STATUS_UPLOAD[status];
}
