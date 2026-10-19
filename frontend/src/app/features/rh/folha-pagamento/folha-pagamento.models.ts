import type { DetalhamentoCalculo } from './fluxo-calculo';

export type TipoCompetencia = 'ORDINARIA' | 'DECIMO_TERCEIRO';

export type StatusCompetencia = 'EM_ABERTO' | 'FECHADA' | 'PUBLICADA';

export type StatusCalculo = 'SUCESSO' | 'ALERTA_VARIACAO' | 'ERRO_CONSISTENCIA';

export interface CompetenciaFolha {
  id: number;
  ano: number;
  mes: number;
  tipo: TipoCompetencia;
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

export interface FolhaLocalState {
  competencias: CompetenciaFolha[];
  jornadas: Record<string, EventoJornada[]>;
  calculos: Record<string, CalculoContratoFolha[]>;
  colaboradoresAtivos: ColaboradorFolhaLocal[];
  competenciasComAvoDecimoTerceiro: Record<string, number[]>;
  reaberturas: RegistroReabertura[];
}
