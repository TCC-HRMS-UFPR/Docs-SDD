import {
  CalculoContratoFolha,
  ColaboradorFolhaLocal,
  CompetenciaFolha,
  EventoJornada,
  FolhaLocalState,
} from './folha-pagamento.models';
import { FLUXO_DEMONSTRACAO } from './motor-folha.models';

export function criarEstadoInicial(): FolhaLocalState {
  const hoje = new Date(2026, 9, 31);
  const atual = referenciaMes(hoje.getFullYear(), hoje.getMonth());
  const anterior = referenciaMes(hoje.getFullYear(), hoje.getMonth() - 1);
  const retrasada = referenciaMes(hoje.getFullYear(), hoje.getMonth() - 2);

  const colaboradoresAtivos: ColaboradorFolhaLocal[] = [
    {
      matricula: 'MAT-00000001',
      cpf: '529.982.247-25',
      nome: 'Marina Souza',
      departamento: 'Tecnologia',
      salarioBase: 7200,
    },
    {
      matricula: 'MAT-00000002',
      cpf: '111.444.777-35',
      nome: 'Rafael Lima',
      departamento: 'Operações',
      salarioBase: 5100,
    },
    {
      matricula: 'MAT-00000003',
      cpf: '935.411.347-80',
      nome: 'Camila Rocha',
      departamento: 'Financeiro',
      salarioBase: 6300,
    },
  ];

  const eventosAtuais = eventosExemplo(colaboradoresAtivos);
  const eventosAnteriores = eventosExemplo(colaboradoresAtivos).map((evento) => ({
    ...evento,
    horasExtras50: Math.max(0, evento.horasExtras50 - 2),
  }));
  const calculosAnteriores = calculosExemplo(colaboradoresAtivos);
  const brutoHistorico =
    Math.round(calculosAnteriores.reduce((total, c) => total + c.totalProventos, 0) * 100) / 100;
  const calculosDecimo = colaboradoresAtivos.map((c) => ({
    matricula: c.matricula,
    colaborador: c.nome,
    departamento: c.departamento,
    salarioBase: c.salarioBase,
    totalProventos: c.salarioBase,
    totalDescontos: 0,
    liquido: c.salarioBase,
    status: 'SUCESSO' as const,
  }));

  const competencias: CompetenciaFolha[] = [
    {
      id: atual.id,
      ano: atual.ano,
      mes: atual.mes,
      tipo: 'ORDINARIA',
      fluxoNome: FLUXO_DEMONSTRACAO,
      totalBrutoLiquidado: 0,
      quantidadeContratosCalculados: 0,
      status: 'ABERTA',
    },
    {
      id: anterior.id,
      ano: anterior.ano,
      mes: anterior.mes,
      tipo: 'ORDINARIA',
      fluxoNome: FLUXO_DEMONSTRACAO,
      totalBrutoLiquidado: brutoHistorico,
      quantidadeContratosCalculados: 3,
      status: 'FECHADA',
    },
    {
      id: retrasada.id,
      ano: retrasada.ano,
      mes: retrasada.mes,
      tipo: 'ORDINARIA',
      fluxoNome: FLUXO_DEMONSTRACAO,
      totalBrutoLiquidado: brutoHistorico,
      quantidadeContratosCalculados: 3,
      status: 'PUBLICADA',
    },
    {
      id: (hoje.getFullYear() - 1) * 1000 + 13,
      ano: hoje.getFullYear() - 1,
      mes: 12,
      tipo: 'DECIMO_TERCEIRO',
      fluxoNome: FLUXO_DEMONSTRACAO,
      totalBrutoLiquidado: 18600,
      quantidadeContratosCalculados: 3,
      status: 'PUBLICADA',
    },
  ];

  return {
    competencias,
    jornadas: {
      [String(atual.id)]: eventosAtuais,
      [String(anterior.id)]: eventosAnteriores,
      [String(retrasada.id)]: eventosAnteriores,
    },
    calculos: {
      [String(anterior.id)]: calculosAnteriores,
      [String(retrasada.id)]: calculosAnteriores,
      [String((hoje.getFullYear() - 1) * 1000 + 13)]: calculosDecimo,
    },
    colaboradoresAtivos,
    competenciasComAvoDecimoTerceiro: {},
    reaberturas: [],
    entradas: {},
    uploads: [],
    historico: [],
  };
}

function referenciaMes(ano: number, indiceMes: number): { id: number; ano: number; mes: number } {
  const data = new Date(ano, indiceMes, 1);
  const anoNormalizado = data.getFullYear();
  const mes = data.getMonth() + 1;
  return { id: anoNormalizado * 100 + mes, ano: anoNormalizado, mes };
}

function eventosExemplo(colaboradores: ColaboradorFolhaLocal[]): EventoJornada[] {
  return colaboradores.map((colaborador, indice) => ({
    linhaOrigem: indice + 2,
    matricula: colaborador.matricula,
    cpf: colaborador.cpf,
    colaborador: colaborador.nome,
    departamento: colaborador.departamento,
    horasNormais: 176,
    horasExtras50: [6, 18, 4][indice],
    horasExtras100: [0, 4, 2][indice],
    faltasJustificadas: indice === 2 ? 1 : 0,
    faltasNaoJustificadas: 0,
    dsr: [1, 3, 1][indice],
    adicionalNoturno: indice === 1 ? 12 : 0,
  }));
}

function calculosExemplo(colaboradores: ColaboradorFolhaLocal[]): CalculoContratoFolha[] {
  return colaboradores.map((colaborador, indice) => {
    const totalProventos = colaborador.salarioBase + [270, 690, 325][indice];
    const totalDescontos = totalProventos * 0.09;
    return {
      matricula: colaborador.matricula,
      colaborador: colaborador.nome,
      departamento: colaborador.departamento,
      salarioBase: colaborador.salarioBase,
      totalProventos: Math.round(totalProventos * 100) / 100,
      totalDescontos: Math.round(totalDescontos * 100) / 100,
      liquido: Math.round((totalProventos - totalDescontos) * 100) / 100,
      status: indice === 1 ? 'ALERTA_VARIACAO' : 'SUCESSO',
    };
  });
}
