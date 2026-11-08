export type TipoVariavel = 'CONTRATUAL' | 'ENTRADA' | 'CALCULO';
export type TipoRubrica = 'PROVENTO' | 'DESCONTO' | 'INFORMATIVA';
export type TipoValorRubrica = 'FIXO' | 'PERCENTUAL' | 'FORMULA';

export interface RubricaFolha {
  id: string;
  codigo: string;
  descricao: string;
  tipo: TipoRubrica;
  tipoValor: TipoValorRubrica;
  valor: number | null;
  formula: string;
  incideINSS: boolean;
  incideFGTS: boolean;
  incideIRRF: boolean;
  habilitada: boolean;
}

export interface VariavelMotor {
  id: string;
  nome: string;
  tipo: TipoVariavel;
  flagRubrica: boolean;
  flagObrigatoria: boolean;
  habilitada: boolean;
  tipoContratual?: 'SALARIO_BASE';
  rubricaId?: string;
  etapaId?: string;
  expressao: string;
  // Dependências extraídas da gramática aritmética temporária ao aplicar no editor.
  dependencias: string[];
}

export interface EtapaMotor {
  id: string;
  habilitada: boolean;
}

export interface FluxoMotor {
  nome: string;
  habilitado: boolean;
  revisao: number;
  etapas: EtapaMotor[];
  variaveis: VariavelMotor[];
}

export interface EntradaVariavelColaborador {
  matricula: string;
  contratoId: string;
  valores: Record<string, number>;
}

export interface UploadFolha {
  id: string;
  competenciaId: number;
  horario: string;
  quantidadeColaboradores: number;
  responsavel: string;
  entradasColaborador: EntradaVariavelColaborador[];
  origem: 'JORNADA' | 'ENTRADAS';
}

export interface EventoHistoricoFolha {
  id: string;
  competenciaId?: number;
  dataHora: string;
  acao: string;
  alvo: string;
  justificativa?: string;
}

export const FLUXO_DEMONSTRACAO = 'Folha mensal demonstrativa';
