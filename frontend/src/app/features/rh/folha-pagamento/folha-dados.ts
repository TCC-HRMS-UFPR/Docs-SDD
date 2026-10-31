import { InjectionToken } from '@angular/core';
import { FolhaLocalState } from './folha-pagamento.models';
import { criarEstadoInicial } from './folha-pagamento.mock';
import { FLUXO_DEMONSTRACAO, FluxoMotor, RubricaFolha } from './motor-folha.models';

// Porta interna da interface. O adaptador HTTP será definido junto à API futura.
export interface FolhaDados {
  lerEstado(): FolhaLocalState;
  salvarEstado(estado: FolhaLocalState): void;
  listarFluxos(): FluxoMotor[];
  salvarFluxo(fluxo: FluxoMotor): void;
  listarRubricas(): RubricaFolha[];
  salvarRubrica(rubrica: RubricaFolha): void;
  limpar(): void;
}

class FolhaDadosMemoria implements FolhaDados {
  private estado = criarEstadoInicial();
  private fluxos = fluxosExemplo();
  private rubricas = rubricasExemplo();
  lerEstado(): FolhaLocalState {
    return structuredClone(this.estado);
  }
  salvarEstado(estado: FolhaLocalState): void {
    this.estado = structuredClone(estado);
  }
  listarFluxos(): FluxoMotor[] {
    return structuredClone(this.fluxos);
  }
  salvarFluxo(fluxo: FluxoMotor): void {
    this.fluxos = [...this.fluxos.filter((f) => f.nome !== fluxo.nome), structuredClone(fluxo)];
  }
  listarRubricas(): RubricaFolha[] {
    return structuredClone(this.rubricas);
  }
  salvarRubrica(rubrica: RubricaFolha): void {
    this.rubricas = [...this.rubricas.filter((r) => r.id !== rubrica.id), structuredClone(rubrica)];
  }
  limpar(): void {
    this.estado = criarEstadoInicial();
    this.fluxos = fluxosExemplo();
    this.rubricas = rubricasExemplo();
  }
}

export const FOLHA_DADOS = new InjectionToken<FolhaDados>('FOLHA_DADOS', {
  providedIn: 'root',
  factory: () => new FolhaDadosMemoria(),
});

function rubricasExemplo(): RubricaFolha[] {
  return [
    {
      id: 'salario',
      codigo: 'DEMO-001',
      descricao: 'Salário base (exemplo)',
      tipo: 'PROVENTO',
      tipoValor: 'FIXO',
      valor: 0,
      formula: '',
      incideINSS: true,
      incideFGTS: true,
      incideIRRF: true,
      habilitada: true,
    },
    {
      id: 'adicional',
      codigo: 'DEMO-002',
      descricao: 'Adicional variável (exemplo)',
      tipo: 'PROVENTO',
      tipoValor: 'FORMULA',
      valor: null,
      formula: 'salario_base * fator',
      incideINSS: true,
      incideFGTS: true,
      incideIRRF: true,
      habilitada: true,
    },
    {
      id: 'desconto',
      codigo: 'DEMO-003',
      descricao: 'Desconto (exemplo)',
      tipo: 'DESCONTO',
      tipoValor: 'FIXO',
      valor: 0,
      formula: '',
      incideINSS: false,
      incideFGTS: false,
      incideIRRF: false,
      habilitada: true,
    },
  ];
}

function fluxosExemplo(): FluxoMotor[] {
  return [
    {
      nome: FLUXO_DEMONSTRACAO,
      habilitado: true,
      revisao: 1,
      etapas: [
        { id: 'etapa_1', habilitada: true },
        { id: 'etapa_2', habilitada: true },
      ],
      variaveis: [
        {
          id: 'salario_base',
          nome: 'Salário base',
          tipo: 'CONTRATUAL',
          tipoContratual: 'SALARIO_BASE',
          flagObrigatoria: true,
          flagRubrica: true,
          rubricaId: 'salario',
          habilitada: true,
          expressao: '',
          dependencias: [],
        },
        {
          id: 'fator',
          nome: 'Fator de exemplo',
          tipo: 'ENTRADA',
          flagObrigatoria: false,
          flagRubrica: false,
          habilitada: true,
          expressao: '',
          dependencias: [],
        },
        {
          id: 'adicional',
          nome: 'Adicional de exemplo',
          tipo: 'CALCULO',
          etapaId: 'etapa_1',
          flagObrigatoria: false,
          flagRubrica: true,
          rubricaId: 'adicional',
          habilitada: true,
          expressao: 'salario_base * fator',
          dependencias: ['salario_base', 'fator'],
        },
        {
          id: 'bruto',
          nome: 'Bruto de exemplo',
          tipo: 'CALCULO',
          etapaId: 'etapa_2',
          flagObrigatoria: false,
          flagRubrica: false,
          habilitada: true,
          expressao: 'salario_base + adicional',
          dependencias: ['salario_base', 'adicional'],
        },
      ],
    },
  ];
}
