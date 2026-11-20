import type {
  EntradaVariavelColaborador,
  UploadFolha,
  EventoHistoricoFolha,
  FluxoMotor,
} from './motor-folha.models';
import type { DetalhamentoCalculo } from './fluxo-calculo';

export type TipoCompetencia = 'ORDINARIA' | 'DECIMO_TERCEIRO';

export type StatusCompetencia = 'ABERTA' | 'CALCULANDO' | 'CALCULADA' | 'FECHADA' | 'PUBLICADA';

export type StatusCalculo = 'SUCESSO' | 'ALERTA_VARIACAO' | 'ERRO_CONSISTENCIA';

export interface CompetenciaFolha {
  id: number;
  ano: number;
  mes: number;
  tipo: TipoCompetencia;
  fluxoNome: string;
  totalBrutoLiquidado: number;
  quantidadeContratosCalculados: number;
  status: StatusCompetencia;
}

export interface EventoJornada {
  linhaOrigem: number;
  matricula: string;
  cpf: string;
  colaborador: string;
  departamento: string;
  horasNormais: number;
  horasExtras50: number;
  horasExtras100: number;
  faltasJustificadas: number;
  faltasNaoJustificadas: number;
  dsr: number;
  adicionalNoturno: number;
}

export interface CalculoContratoFolha {
  matricula: string;
  colaborador: string;
  departamento: string;
  salarioBase: number;
  totalProventos: number;
  totalDescontos: number;
  liquido: number;
  status: StatusCalculo;
  detalhamento?: DetalhamentoCalculo;
}

export interface TotaisFolha {
  custoTotalFolha: number;
  totalLiquido: number;
  totalEncargosSociais: number;
}

export interface ResumoCalculoFolha {
  competencia: CompetenciaFolha;
  totais: TotaisFolha;
  contratos: CalculoContratoFolha[];
}

export interface ReabrirCompetenciaRequest {
  justificativa: string;
}

export interface RegistroReabertura {
  competenciaId: number;
  gestorId: string;
  dataHora: string;
  justificativa: string;
}

export interface ColaboradorFolhaLocal {
  matricula: string;
  cpf: string;
  nome: string;
  departamento: string;
  salarioBase: number;
}

export interface ContextoEntradasFolha {
  fluxo: FluxoMotor;
  colaboradores: Pick<
    ColaboradorFolhaLocal,
    'matricula' | 'nome' | 'departamento' | 'salarioBase'
  >[];
}

export interface FolhaLocalState {
  competencias: CompetenciaFolha[];
  jornadas: Record<string, EventoJornada[]>;
  calculos: Record<string, CalculoContratoFolha[]>;
  colaboradoresAtivos: ColaboradorFolhaLocal[];
  competenciasComAvoDecimoTerceiro: Record<string, number[]>;
  reaberturas: RegistroReabertura[];
  entradas: Record<string, EntradaVariavelColaborador[]>;
  contextosEntradas?: Record<string, ContextoEntradasFolha>;
  uploads: UploadFolha[];
  historico: EventoHistoricoFolha[];
}

export function competenciaEditavel(status: StatusCompetencia): boolean {
  return status === 'ABERTA' || status === 'CALCULADA';
}
export const ROTULOS_STATUS: Record<StatusCompetencia, string> = {
  ABERTA: 'Aberta',
  CALCULANDO: 'Calculando',
  CALCULADA: 'Calculada',
  FECHADA: 'Fechada',
  PUBLICADA: 'Publicada',
};
export function severidadeCompetencia(status: StatusCompetencia): 'success' | 'warn' | 'info' {
  return status === 'PUBLICADA' || status === 'CALCULADA'
    ? 'success'
    : status === 'ABERTA'
      ? 'warn'
      : 'info';
}

const formatadorDataHora = new Intl.DateTimeFormat('pt-BR', {
  dateStyle: 'short',
  timeStyle: 'short',
  timeZone: 'America/Sao_Paulo',
});
export function formatarDataHora(instante: string): string {
  return formatadorDataHora.format(new Date(instante));
}
