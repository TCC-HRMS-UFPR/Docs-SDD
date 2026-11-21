// Respostas no formato dos DTOs Java da folha, com valores do seed de demonstração. Usadas só nos testes.
// Competência e folha vêm de frontend/src/testing/api/, gravados pelo backend (ExemplosApiFrontendMvcTest).
import competenciaGravada from '../../../testing/api/competencia.json';
import folhaGravada from '../../../testing/api/folha-pagamento.json';
import {
  CompetenciaResponse,
  FolhaPagamentoResponse,
  UploadResponse,
  VariavelResponse,
} from './folha-api.models';

export function competenciaOutubro(
  parcial: Partial<CompetenciaResponse> = {},
): CompetenciaResponse {
  return { ...(competenciaGravada as CompetenciaResponse), ...parcial };
}

export function competenciaNovembroAberta(): CompetenciaResponse {
  return {
    ano: 2026,
    mes: 'NOVEMBRO',
    tipo: 'ORDINARIA',
    status: 'ABERTA',
    totalBrutoCalculado: null,
    totalContratosCalculados: null,
    idUploadUtilizado: null,
  };
}

export function upload(parcial: Partial<UploadResponse> = {}): UploadResponse {
  return {
    id: 5,
    horario: '2026-11-19T16:30:00-03:00',
    idColaboradorResponsavel: 2,
    nomeResponsavel: 'Rafael Moreira Santos',
    status: 'CALCULANDO',
    mensagemFalha: null,
    contratosAusentes: ['MAT-00000007'],
    ...parcial,
  };
}

export function uploadFalho(): UploadResponse {
  return upload({
    id: 3,
    horario: '2026-10-27T15:05:00-03:00',
    status: 'FALHO',
    mensagemFalha: 'A matrícula MAT-00000004 não tem as entradas obrigatórias: HORAS_EXTRAS_50.',
    contratosAusentes: [],
  });
}

export function folhaCamila(): FolhaPagamentoResponse {
  return structuredClone(folhaGravada as FolhaPagamentoResponse);
}

export function folhaSimples(matricula: string, liquido: number): FolhaPagamentoResponse {
  return {
    matricula,
    proventos: [{ variavel: 'SALARIO', valor: liquido }],
    descontos: [],
    informativos: [],
    valoresNaoRubrica: [],
    totalProventos: liquido,
    totalDescontos: 0,
    salarioLiquido: liquido,
  };
}

export const VARIAVEIS_SEED: VariavelResponse[] = [
  {
    id: 1,
    nome: 'REMUNERACAO',
    tipo: 'CONTRATUAL',
    tipoRubrica: null,
    flagObrigatoria: false,
    expressao: null,
  },
  {
    id: 4,
    nome: 'HORAS_EXTRAS_50',
    tipo: 'ENTRADA',
    tipoRubrica: null,
    flagObrigatoria: true,
    expressao: null,
  },
  {
    id: 5,
    nome: 'FALTAS_DIAS',
    tipo: 'ENTRADA',
    tipoRubrica: null,
    flagObrigatoria: false,
    expressao: null,
  },
  {
    id: 14,
    nome: 'INSS',
    tipo: 'CALCULO',
    tipoRubrica: 'DESCONTO',
    flagObrigatoria: false,
    expressao: '#BASE_INSS * 0.075',
  },
];

/** Corpo de erro do ApiExceptionHandler (Problem Details). */
export function problema(detail: string, title = 'Conflito'): { title: string; detail: string } {
  return { title, detail };
}
