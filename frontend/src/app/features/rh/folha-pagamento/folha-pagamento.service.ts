import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, Subject, catchError, defer, map, of, throwError, tap, takeUntil } from 'rxjs';
import {
  CalculoContratoFolha,
  ColaboradorFolhaLocal,
  CompetenciaFolha,
  EventoJornada,
  FolhaLocalState,
  ReabrirCompetenciaRequest,
  ResumoCalculoFolha,
  TotaisFolha,
} from './folha-pagamento.models';

import Keycloak from 'keycloak-js';
import { definicaoDemonstracao, executarFluxo, RascunhoFluxo, validarFluxo } from './fluxo-calculo';

const STORAGE_KEY = 'volsung:folha-pagamento:v1';
const API_BASE = '/api/folha/competencias';
const CPFS_POR_MATRICULA: Record<string, string> = {
  'MAT-00000001': '529.982.247-25',
  'MAT-00000002': '111.444.777-35',
  'MAT-00000003': '935.411.347-80',
};

@Injectable({ providedIn: 'root' })
export class FolhaPagamentoService {
  private readonly http = inject(HttpClient);

  private readonly keycloak = inject(Keycloak, { optional: true });
  readonly modo = signal<'NAO_SELECIONADO' | 'DEMONSTRACAO' | 'API'>('NAO_SELECIONADO');
  private conta: string | null = null;
  private estadoDemonstracao: FolhaLocalState | null = null;
  private readonly rascunhos = new Map<number, RascunhoFluxo>();
  private readonly trocaDeSessao = new Subject<void>();

  constructor() {
    if (localStorage.getItem(STORAGE_KEY) === null) this.salvarEstado(criarEstadoInicial());
  }

  vincularConta(conta: string | null): void {
    if (conta === this.conta) return;
    this.trocaDeSessao.next();
    this.conta = conta;
    this.modo.set('NAO_SELECIONADO');
    this.estadoDemonstracao = null;
    this.rascunhos.clear();
  }

  selecionarModo(modo: 'DEMONSTRACAO' | 'API'): void {
    this.vincularConta(this.keycloak?.subject ?? null);
    if (this.modo() !== 'NAO_SELECIONADO') return;
    if (modo === 'DEMONSTRACAO') this.estadoDemonstracao = criarEstadoInicial();
    this.modo.set(modo);
  }

  voltarAEscolha(): void {
    if (this.modo() === 'API') {
      this.trocaDeSessao.next();
      this.modo.set('NAO_SELECIONADO');
    }
  }

  buscarRascunho(id: number): RascunhoFluxo | null {
    this.conferirConta();
    const rascunho = this.rascunhos.get(id);
    return rascunho ? structuredClone(rascunho) : null;
  }

  guardarRascunho(id: number, rascunho: RascunhoFluxo): void {
    this.conferirConta();
    if (this.modo() !== 'DEMONSTRACAO' || this.competenciaLocal(id).status !== 'EM_ABERTO')
      throw new Error('O rascunho só pode ser guardado em uma demonstração em aberto.');
    if (validarFluxo(rascunho.definicao).diagnosticos.some((d) => d.nivel === 'erro'))
      throw new Error('Corrija os erros do fluxo antes de guardar.');
    this.rascunhos.set(id, structuredClone(rascunho));
  }

  listarAnos(): Observable<number[]> {
    return this.executar(this.http.get<number[]>(`${API_BASE}/anos`), () =>
      [...new Set(this.estadoLocal().competencias.map((c) => c.ano))].sort((a, b) => b - a),
    );
  }

  listarCompetencias(ano: number): Observable<CompetenciaFolha[]> {
    const params = new HttpParams().set('ano', ano);
    return this.executar(this.http.get<CompetenciaFolha[]>(API_BASE, { params }), () =>
      this.estadoLocal().competencias.filter((c) => c.ano === ano),
    ).pipe(map((c) => this.ordenarCompetencias(c)));
  }

  buscarCompetencia(id: number): Observable<CompetenciaFolha> {
    return this.executar(this.http.get<CompetenciaFolha>(`${API_BASE}/${id}`), () =>
      this.competenciaLocal(id),
    );
  }

  listarEventos(id: number): Observable<EventoJornada[]> {
    return this.executar(
      this.http.get<EventoJornada[]>(`${API_BASE}/${id}/jornadas`),
      () => this.estadoLocal().jornadas[String(id)] ?? [],
    );
  }

  validarPrevia(id: number, eventos: EventoJornada[]): Observable<EventoJornada[]> {
    return this.executar(
      this.http.post<EventoJornada[]>(`${API_BASE}/${id}/jornadas/validar`, { eventos }),
      () => this.validarEventosLocais(id, eventos),
    );
  }

  salvarEventos(id: number, eventos: EventoJornada[]): Observable<EventoJornada[]> {
    return this.executar(
      this.http.post<EventoJornada[]>(`${API_BASE}/${id}/jornadas`, { eventos }),
      () => {
        const validados = this.validarEventosLocais(id, eventos);
        const estado = this.estadoLocal();
        this.salvarEstado({
          ...estado,
          jornadas: { ...estado.jornadas, [id]: validados },
          calculos: { ...estado.calculos, [id]: [] },
          competencias: estado.competencias.map((c) =>
            c.id === id ? { ...c, totalBrutoLiquidado: 0, quantidadeContratosCalculados: 0 } : c,
          ),
          competenciasComAvoDecimoTerceiro: this.calcularAvosDaCompetencia(
            id,
            validados,
            estado.competenciasComAvoDecimoTerceiro,
          ),
        });
        return validados;
      },
    );
  }

  buscarResumoCalculo(id: number): Observable<ResumoCalculoFolha> {
    return this.executar(this.http.get<ResumoCalculoFolha>(`${API_BASE}/${id}/calculos`), () =>
      this.resumoLocal(id),
    );
  }

  recalcular(id: number): Observable<ResumoCalculoFolha> {
    return this.executar(
      this.http.post<ResumoCalculoFolha>(`${API_BASE}/${id}/calculos`, {}),
      () => {
        const competencia = this.competenciaLocal(id);
        if (competencia.status !== 'EM_ABERTO')
          throw new Error('Somente competências em aberto podem ser recalculadas.');
        const estado = this.estadoLocal();
        const calculos = this.calcularContratos(
          estado.colaboradoresAtivos,
          estado.jornadas[String(id)] ?? [],
        );
        const atualizada = {
          ...competencia,
          totalBrutoLiquidado: this.arredondar(calculos.reduce((t, c) => t + c.totalProventos, 0)),
          quantidadeContratosCalculados: calculos.length,
        };
        this.salvarEstado({
          ...estado,
          competencias: estado.competencias.map((c) => (c.id === id ? atualizada : c)),
          calculos: { ...estado.calculos, [id]: calculos },
        });
        return this.resumoLocal(id);
      },
    );
  }

  fechar(id: number): Observable<CompetenciaFolha> {
    return this.executar(this.http.post<CompetenciaFolha>(`${API_BASE}/${id}/fechar`, {}), () => {
      const estado = this.estadoLocal(),
        competencia = this.competenciaLocal(id),
        calculos = estado.calculos[String(id)] ?? [];
      if (competencia.status !== 'EM_ABERTO')
        throw new Error('A competência precisa estar em aberto para ser fechada.');
      if (!calculos.length) throw new Error('Calcule a folha antes de fechar a competência.');
      if (calculos.some((c) => c.status === 'ERRO_CONSISTENCIA'))
        throw new Error('Existem erros de consistência que impedem o fechamento.');
      const atualizada = { ...competencia, status: 'FECHADA' as const };
      this.salvarEstado({
        ...estado,
        competencias: estado.competencias.map((c) => (c.id === id ? atualizada : c)),
      });
      return atualizada;
    });
  }

  reabrir(id: number, request: ReabrirCompetenciaRequest): Observable<CompetenciaFolha> {
    return this.executar(
      this.http.post<CompetenciaFolha>(`${API_BASE}/${id}/reabrir`, request),
      () => {
        const justificativa = request.justificativa.trim();
        if (justificativa.length < 20)
          throw new Error('A justificativa deve ter pelo menos 20 caracteres.');
        const estado = this.estadoLocal(),
          competencia = this.competenciaLocal(id);
        if (competencia.status !== 'FECHADA')
          throw new Error('Somente competências fechadas podem ser reabertas.');
        const atualizada = { ...competencia, status: 'EM_ABERTO' as const };
        this.salvarEstado({
          ...estado,
          competencias: estado.competencias.map((c) => (c.id === id ? atualizada : c)),
          reaberturas: [
            ...estado.reaberturas,
            {
              competenciaId: id,
              gestorId: this.conta ?? 'usuario-autenticado',
              dataHora: new Date().toISOString(),
              justificativa,
            },
          ],
        });
        return atualizada;
      },
    );
  }

  private conferirConta(): void {
    if (this.keycloak && this.conta !== (this.keycloak.subject ?? null)) {
      this.vincularConta(this.keycloak.subject ?? null);
      throw new Error('A sessão mudou. Selecione novamente o modo da folha.');
    }
  }

  private executar<T>(api: Observable<T>, local: () => T): Observable<T> {
    return defer(() => {
      this.conferirConta();
      if (this.modo() === 'DEMONSTRACAO') return of(local());
      return api.pipe(
        takeUntil(this.trocaDeSessao),
        tap(() => this.modo.set('API')),
        catchError((error: unknown) => {
          if (
            this.modo() === 'NAO_SELECIONADO' &&
            error instanceof HttpErrorResponse &&
            [404, 501].includes(error.status)
          )
            return of(local());
          return throwError(() => error);
        }),
      );
    });
  }

  private validarEventosLocais(id: number, eventos: EventoJornada[]): EventoJornada[] {
    const competencia = this.competenciaLocal(id);
    if (competencia.status !== 'EM_ABERTO') {
      throw new Error('Uma competência fechada ou publicada não pode receber alterações.');
    }

    const colaboradores = new Map(
      this.estadoLocal().colaboradoresAtivos.map((colaborador) => [
        colaborador.matricula,
        colaborador,
      ]),
    );
    const colaboradoresPorCpf = new Map(
      [...colaboradores.values()].map((colaborador) => [
        somenteDigitos(colaborador.cpf),
        colaborador,
      ]),
    );

    return eventos.map((evento) => {
      const colaborador = colaboradores.get(evento.matricula);
      if (!colaborador) {
        throw new Error(
          `Erro na linha ${evento.linhaOrigem}: Matrícula ${evento.matricula} não localizada na base de dados.`,
        );
      }
      if (evento.cpf) {
        const colaboradorDoCpf = colaboradoresPorCpf.get(somenteDigitos(evento.cpf));
        if (!colaboradorDoCpf) {
          throw new Error(
            `Erro na linha ${evento.linhaOrigem}: CPF ${evento.cpf} não localizado na base de dados.`,
          );
        }
        if (colaboradorDoCpf.matricula !== evento.matricula) {
          throw new Error(
            `Erro na linha ${evento.linhaOrigem}: CPF ${evento.cpf} não corresponde à matrícula ${evento.matricula}.`,
          );
        }
      }
      return { ...evento, cpf: colaborador.cpf };
    });
  }

  private calcularContratos(
    colaboradores: ColaboradorFolhaLocal[],
    eventos: EventoJornada[],
  ): CalculoContratoFolha[] {
    const eventosPorMatricula = new Map(eventos.map((evento) => [evento.matricula, evento]));
    return colaboradores.map((colaborador, indice) => {
      const evento = eventosPorMatricula.get(colaborador.matricula);
      const entradas = {
        salarioBase: colaborador.salarioBase,
        horasNormais: evento?.horasNormais ?? 0,
        horasExtras50: evento?.horasExtras50 ?? 0,
        horasExtras100: evento?.horasExtras100 ?? 0,
        adicionalNoturno: evento?.adicionalNoturno ?? 0,
        dsr: evento?.dsr ?? 0,
        faltasJustificadas: evento?.faltasJustificadas ?? 0,
        faltasNaoJustificadas: evento?.faltasNaoJustificadas ?? 0,
      };
      const execucao = executarFluxo(definicaoDemonstracao(), entradas);
      if (execucao.diagnosticos.some((d) => d.nivel === 'erro'))
        throw new Error('Não foi possível executar a definição da demonstração.');
      const {
        variaveis,
        proventos: totalProventos,
        descontos: totalDescontos,
        liquido,
      } = execucao.valores;

      return {
        matricula: colaborador.matricula,
        colaborador: colaborador.nome,
        departamento: colaborador.departamento,
        salarioBase: colaborador.salarioBase,
        detalhamento: { versao: 1, entradas, execucao },
        totalProventos,
        totalDescontos,
        liquido,
        status:
          indice === 1 && variaveis > colaborador.salarioBase * 0.15
            ? 'ALERTA_VARIACAO'
            : 'SUCESSO',
      };
    });
  }

  private calcularAvosDaCompetencia(
    competenciaId: number,
    eventos: EventoJornada[],
    atual: Record<string, number[]>,
  ): Record<string, number[]> {
    const competencia = this.competenciaLocal(competenciaId);
    const diasDoMes = new Date(competencia.ano, Math.min(competencia.mes, 12), 0).getDate();
    const atualizado = Object.fromEntries(
      Object.entries(atual).map(([matricula, competencias]) => [
        matricula,
        competencias.filter((id) => id !== competenciaId),
      ]),
    );

    for (const evento of eventos) {
      if (diasDoMes - evento.faltasNaoJustificadas >= 15) {
        atualizado[evento.matricula] = [...(atualizado[evento.matricula] ?? []), competenciaId];
      }
    }
    return atualizado;
  }

  private resumoLocal(id: number): ResumoCalculoFolha {
    const estado = this.estadoLocal();
    const contratos = estado.calculos[String(id)] ?? [];
    const totalProventos = contratos.reduce((total, item) => total + item.totalProventos, 0);
    const totalLiquido = contratos.reduce((total, item) => total + item.liquido, 0);
    const totalEncargosSociais = this.arredondar(totalProventos * 0.28);
    const totais: TotaisFolha = {
      custoTotalFolha: this.arredondar(totalProventos + totalEncargosSociais),
      totalLiquido: this.arredondar(totalLiquido),
      totalEncargosSociais,
    };
    return { competencia: this.competenciaLocal(id), totais, contratos };
  }

  private competenciaLocal(id: number): CompetenciaFolha {
    const competencia = this.estadoLocal().competencias.find((item) => item.id === id);
    if (!competencia) {
      throw new Error('Competência não localizada.');
    }
    return competencia;
  }

  private estadoLocal(): FolhaLocalState {
    if (this.estadoDemonstracao) return this.estadoDemonstracao;
    const existente = readLocalValue<FolhaLocalState>(STORAGE_KEY);
    if (existente) {
      const colaboradoresAtivos = existente.colaboradoresAtivos.map((colaborador) => ({
        ...colaborador,
        cpf: colaborador.cpf || CPFS_POR_MATRICULA[colaborador.matricula] || '',
      }));
      const cpfPorMatricula = new Map(
        colaboradoresAtivos.map((colaborador) => [colaborador.matricula, colaborador.cpf]),
      );
      const jornadas = Object.fromEntries(
        Object.entries(existente.jornadas).map(([competenciaId, eventos]) => [
          competenciaId,
          eventos.map((evento) => ({
            ...evento,
            cpf: evento.cpf || cpfPorMatricula.get(evento.matricula) || '',
          })),
        ]),
      );
      const normalizado = {
        ...existente,
        colaboradoresAtivos,
        jornadas,
        competenciasComAvoDecimoTerceiro: existente.competenciasComAvoDecimoTerceiro ?? {},
      };
      return normalizado;
    }

    if (localStorage.getItem(STORAGE_KEY) !== null)
      throw new Error(
        'O registro local antigo não pôde ser lido e foi preservado. Abra uma nova demonstração.',
      );
    const inicial = criarEstadoInicial();
    this.salvarEstado(inicial);
    return inicial;
  }

  private salvarEstado(estado: FolhaLocalState): void {
    if (this.modo() === 'DEMONSTRACAO') this.estadoDemonstracao = estado;
    else writeLocalValue(STORAGE_KEY, estado);
  }

  private ordenarCompetencias(competencias: CompetenciaFolha[]): CompetenciaFolha[] {
    return [...competencias].sort((a, b) => {
      if (a.ano !== b.ano) {
        return b.ano - a.ano;
      }
      return b.mes - a.mes;
    });
  }

  private arredondar(valor: number): number {
    return Math.round(valor * 100) / 100;
  }
}

function criarEstadoInicial(): FolhaLocalState {
  const hoje = new Date();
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

  const competencias: CompetenciaFolha[] = [
    {
      id: atual.id,
      ano: atual.ano,
      mes: atual.mes,
      tipo: 'ORDINARIA',
      totalBrutoLiquidado: 0,
      quantidadeContratosCalculados: 0,
      status: 'EM_ABERTO',
    },
    {
      id: anterior.id,
      ano: anterior.ano,
      mes: anterior.mes,
      tipo: 'ORDINARIA',
      totalBrutoLiquidado: 19475.32,
      quantidadeContratosCalculados: 3,
      status: 'FECHADA',
    },
    {
      id: retrasada.id,
      ano: retrasada.ano,
      mes: retrasada.mes,
      tipo: 'ORDINARIA',
      totalBrutoLiquidado: 19188.9,
      quantidadeContratosCalculados: 3,
      status: 'PUBLICADA',
    },
    {
      id: (hoje.getFullYear() - 1) * 1000 + 13,
      ano: hoje.getFullYear() - 1,
      mes: 13,
      tipo: 'DECIMO_TERCEIRO',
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
    },
    colaboradoresAtivos,
    competenciasComAvoDecimoTerceiro: {},
    reaberturas: [],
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

function somenteDigitos(valor: string): string {
  return valor.replace(/\D/g, '');
}

function readLocalValue<T>(key: string): T | null {
  const rawValue = localStorage.getItem(key);
  if (rawValue === null) {
    return null;
  }

  try {
    return JSON.parse(rawValue) as T;
  } catch {
    return null;
  }
}

function writeLocalValue<T>(key: string, value: T): void {
  localStorage.setItem(key, JSON.stringify(value));
}
