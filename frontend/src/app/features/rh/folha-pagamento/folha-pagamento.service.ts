import { Injectable, inject, signal } from '@angular/core';
import { Observable, defer, of } from 'rxjs';
import Keycloak from 'keycloak-js';
import {
  CalculoContratoFolha,
  ColaboradorFolhaLocal,
  CompetenciaFolha,
  EventoJornada,
  FolhaLocalState,
  TipoCompetencia,
  ReabrirCompetenciaRequest,
  ResumoCalculoFolha,
  competenciaEditavel,
  ContextoEntradasFolha,
} from './folha-pagamento.models';
import { definicaoDemonstracao, executarFluxo, RascunhoFluxo, validarFluxo } from './fluxo-calculo';
import { FOLHA_DADOS } from './folha-dados';
import {
  EntradaVariavelColaborador,
  FLUXO_DEMONSTRACAO,
  FluxoMotor,
  RubricaFolha,
} from './motor-folha.models';
import { validarMotor, validarRubrica } from './motor-folha.validation';

@Injectable({ providedIn: 'root' })
export class FolhaPagamentoService {
  private readonly dados = inject(FOLHA_DADOS);
  private readonly keycloak = inject(Keycloak, { optional: true });
  readonly modo = signal<'NAO_SELECIONADO' | 'DEMONSTRACAO' | 'API'>('NAO_SELECIONADO');
  readonly revisaoDados = signal(0);
  private conta: string | null = null;
  private readonly rascunhos = new Map<number, RascunhoFluxo>();

  vincularConta(conta: string | null): void {
    if (conta === this.conta) return;
    this.conta = conta;
    this.modo.set('NAO_SELECIONADO');
    this.dados.limpar();
    this.rascunhos.clear();
    this.revisaoDados.update((r) => r + 1);
  }

  selecionarModo(modo: 'DEMONSTRACAO' | 'API'): void {
    this.vincularConta(this.keycloak?.subject ?? null);
    if (this.modo() === 'NAO_SELECIONADO') this.modo.set(modo);
  }

  voltarAEscolha(): void {
    this.modo.set('NAO_SELECIONADO');
  }

  buscarRascunho(id: number): RascunhoFluxo | null {
    this.conferirSessao();
    const rascunho = this.rascunhos.get(id);
    return rascunho ? structuredClone(rascunho) : null;
  }

  guardarRascunho(id: number, rascunho: RascunhoFluxo): void {
    this.conferirSessao();
    this.exigirEditavel(id);
    if (validarFluxo(rascunho.definicao).diagnosticos.some((d) => d.nivel === 'erro'))
      throw new Error('Corrija os erros do fluxo antes de guardar.');
    this.rascunhos.set(id, structuredClone(rascunho));
  }

  listarAnos(): Observable<number[]> {
    return this.executar(() =>
      [...new Set(this.dados.lerEstado().competencias.map((c) => c.ano))].sort((a, b) => b - a),
    );
  }
  listarCompetencias(ano: number, fluxoNome?: string): Observable<CompetenciaFolha[]> {
    return this.executar(() =>
      this.dados
        .lerEstado()
        .competencias.filter((c) => c.ano === ano && (!fluxoNome || c.fluxoNome === fluxoNome))
        .sort((a, b) => b.ano - a.ano || b.mes - a.mes),
    );
  }
  abrirCompetencia(
    ano: number,
    mes: number,
    tipo: TipoCompetencia,
    fluxoNome: string,
  ): Observable<CompetenciaFolha> {
    return this.executar(() => {
      if (
        !Number.isInteger(ano) ||
        ano < 1900 ||
        ano > 9999 ||
        !Number.isInteger(mes) ||
        mes < 1 ||
        mes > 12 ||
        !['ORDINARIA', 'DECIMO_TERCEIRO'].includes(tipo)
      )
        throw new Error('Informe ano, mês e tipo válidos.');
      if (!this.dados.listarFluxos().some((f) => f.nome === fluxoNome && f.habilitado))
        throw new Error('Selecione um fluxo habilitado.');
      const estado = this.dados.lerEstado();
      if (
        estado.competencias.some(
          (c) => c.ano === ano && c.mes === mes && c.tipo === tipo && c.fluxoNome === fluxoNome,
        )
      )
        throw new Error('O período já está vinculado a este fluxo.');
      const competencia: CompetenciaFolha = {
        id: Math.max(0, ...estado.competencias.map((c) => c.id)) + 1,
        ano,
        mes,
        tipo,
        fluxoNome,
        status: 'ABERTA',
        totalBrutoLiquidado: 0,
        quantidadeContratosCalculados: 0,
      };
      estado.competencias.push(competencia);
      this.registrarHistorico(estado, 'ABERTURA', fluxoNome, competencia.id);
      this.dados.salvarEstado(estado);
      return competencia;
    });
  }
  buscarCompetencia(id: number): Observable<CompetenciaFolha> {
    return this.executar(() => this.competenciaLocal(id));
  }
  listarEventos(id: number): Observable<EventoJornada[]> {
    return this.executar(() => {
      this.competenciaLocal(id);
      return this.dados.lerEstado().jornadas[id] ?? [];
    });
  }
  validarPrevia(id: number, eventos: EventoJornada[]): Observable<EventoJornada[]> {
    return this.executar(() => this.validarEventosLocais(id, eventos));
  }
  salvarEventos(id: number, eventos: EventoJornada[]): Observable<EventoJornada[]> {
    return this.executar(() => {
      const validados = this.validarEventosLocais(id, eventos);
      const estado = this.dados.lerEstado();
      estado.jornadas[id] = validados;
      this.invalidarCalculo(estado, id);
      this.registrarUpload(estado, id, 'JORNADA', validados.length);
      this.dados.salvarEstado(estado);
      return validados;
    });
  }
  buscarResumoCalculo(id: number): Observable<ResumoCalculoFolha> {
    return this.executar(() => this.resumoLocal(id));
  }
  motivoSimulacaoIndisponivel(competencia: CompetenciaFolha): string {
    this.revisaoDados();
    if (competencia.fluxoNome !== FLUXO_DEMONSTRACAO || competencia.tipo !== 'ORDINARIA')
      return 'O processamento deste fluxo depende do backend.';
    if (!this.dados.listarFluxos().some((f) => f.nome === competencia.fluxoNome && f.habilitado))
      return 'O fluxo está desabilitado.';
    return '';
  }
  recalcular(id: number): Observable<ResumoCalculoFolha> {
    return this.executar(() => {
      const competencia = this.exigirEditavel(id);
      const motivo = this.motivoSimulacaoIndisponivel(competencia);
      if (motivo)
        throw new Error(
          `${motivo} A simulação aritmética está disponível apenas para a competência ordinária do fluxo demonstrativo original.`,
        );
      const estado = this.dados.lerEstado();
      // O lote só é substituído após a conclusão integral da simulação.
      const calculos = this.calcularContratos(
        estado.colaboradoresAtivos,
        estado.jornadas[id] ?? [],
      );
      const atualizada: CompetenciaFolha = {
        ...competencia,
        status: 'CALCULADA',
        totalBrutoLiquidado: this.arredondar(calculos.reduce((t, c) => t + c.totalProventos, 0)),
        quantidadeContratosCalculados: calculos.length,
      };
      estado.competencias = estado.competencias.map((c) => (c.id === id ? atualizada : c));
      estado.calculos[id] = calculos;
      this.registrarHistorico(estado, 'SIMULACAO', competencia.fluxoNome, id);
      this.dados.salvarEstado(estado);
      return this.resumoLocal(id);
    });
  }
  fechar(id: number): Observable<CompetenciaFolha> {
    return this.executar(() => {
      this.exigirGestor();
      const competencia = this.competenciaLocal(id);
      const estado = this.dados.lerEstado(),
        calculos = estado.calculos[id] ?? [];
      if (competencia.status !== 'CALCULADA' || !calculos.length)
        throw new Error('Calcule e revise a folha antes de fechar a competência.');
      if (calculos.some((c) => c.status === 'ERRO_CONSISTENCIA'))
        throw new Error('Existem erros de consistência que impedem o fechamento.');
      const atualizada = { ...competencia, status: 'FECHADA' as const };
      const fluxo = this.dados.listarFluxos().find((f) => f.nome === competencia.fluxoNome);
      if (fluxo) {
        estado.contextosEntradas ??= {};
        estado.contextosEntradas[id] = structuredClone({
          fluxo,
          colaboradores: estado.colaboradoresAtivos.map(
            ({ matricula, nome, departamento, salarioBase }) => ({
              matricula,
              nome,
              departamento,
              salarioBase,
            }),
          ),
        });
      }
      estado.competencias = estado.competencias.map((c) => (c.id === id ? atualizada : c));
      this.registrarHistorico(estado, 'FECHAMENTO', competencia.fluxoNome, id);
      this.dados.salvarEstado(estado);
      return atualizada;
    });
  }
  reabrir(id: number, request: ReabrirCompetenciaRequest): Observable<CompetenciaFolha> {
    return this.executar(() => {
      this.exigirGestor();
      const justificativa = request.justificativa.trim();
      if (justificativa.length < 20 || justificativa.length > 500)
        throw new Error('A justificativa deve ter entre 20 e 500 caracteres.');
      const competencia = this.competenciaLocal(id),
        estado = this.dados.lerEstado();
      if (!['FECHADA', 'PUBLICADA'].includes(competencia.status))
        throw new Error('Somente competências encerradas podem ser reabertas.');
      const atualizada = {
        ...competencia,
        status: 'ABERTA' as const,
        totalBrutoLiquidado: 0,
        quantidadeContratosCalculados: 0,
      };
      estado.competencias = estado.competencias.map((c) => (c.id === id ? atualizada : c));
      estado.calculos[id] = [];
      estado.reaberturas.push({
        competenciaId: id,
        gestorId: this.conta ?? 'demonstracao',
        dataHora: new Date().toISOString(),
        justificativa,
      });
      this.registrarHistorico(estado, 'REABERTURA', competencia.fluxoNome, id, justificativa);
      this.dados.salvarEstado(estado);
      return atualizada;
    });
  }

  listarFluxos(): Observable<FluxoMotor[]> {
    return this.executar(() => this.dados.listarFluxos());
  }
  salvarFluxo(fluxo: FluxoMotor): Observable<FluxoMotor> {
    return this.executar(() => {
      this.exigirGestor();
      const erros = validarMotor(fluxo, this.dados.listarRubricas());
      if (erros.length) throw new Error(erros.join(' '));
      const atual = this.dados
        .listarFluxos()
        .find(
          (f) => f.nome.toLocaleLowerCase('pt-BR') === fluxo.nome.trim().toLocaleLowerCase('pt-BR'),
        );
      if (atual && atual.nome !== fluxo.nome.trim())
        throw new Error('Já existe um fluxo com este nome.');
      if (atual && atual.revisao !== fluxo.revisao)
        throw new Error('O fluxo mudou nesta sessão. Recarregue antes de salvar.');
      const salvo = {
        ...structuredClone(fluxo),
        nome: fluxo.nome.trim(),
        revisao: (atual?.revisao ?? 0) + 1,
      };
      this.dados.salvarFluxo(salvo);
      const estado = this.dados.lerEstado();
      for (const competencia of estado.competencias.filter(
        (c) => c.fluxoNome === salvo.nome && competenciaEditavel(c.status),
      ))
        this.invalidarCalculo(estado, competencia.id);
      this.registrarHistorico(estado, 'CONFIGURACAO_FLUXO', salvo.nome);
      this.dados.salvarEstado(estado);
      this.revisaoDados.update((r) => r + 1);
      return salvo;
    });
  }
  listarRubricas(): Observable<RubricaFolha[]> {
    return this.executar(() => this.dados.listarRubricas());
  }
  salvarRubrica(rubrica: RubricaFolha): Observable<RubricaFolha> {
    return this.executar(() => {
      this.exigirGestor();
      const erros = validarRubrica(rubrica);
      if (
        this.dados
          .listarRubricas()
          .some(
            (r) =>
              r.id !== rubrica.id && r.codigo.toLowerCase() === rubrica.codigo.trim().toLowerCase(),
          )
      )
        erros.push('Já existe uma rubrica com este código.');
      if (erros.length) throw new Error(erros.join(' '));
      const salvo = {
        ...rubrica,
        codigo: rubrica.codigo.trim(),
        descricao: rubrica.descricao.trim(),
      };
      this.dados.salvarRubrica(salvo);
      const fluxos = this.dados
        .listarFluxos()
        .filter((f) => f.variaveis.some((v) => v.rubricaId === salvo.id));
      const estado = this.dados.lerEstado();
      for (const c of estado.competencias.filter(
        (c) => competenciaEditavel(c.status) && fluxos.some((f) => f.nome === c.fluxoNome),
      ))
        this.invalidarCalculo(estado, c.id);
      this.registrarHistorico(estado, 'CONFIGURACAO_RUBRICA', salvo.codigo);
      this.dados.salvarEstado(estado);
      this.revisaoDados.update((r) => r + 1);
      return salvo;
    });
  }
  listarColaboradores(): Observable<ColaboradorFolhaLocal[]> {
    return this.executar(() => this.dados.lerEstado().colaboradoresAtivos);
  }
  listarEntradas(id: number): Observable<EntradaVariavelColaborador[]> {
    return this.executar(() => {
      this.competenciaLocal(id);
      return this.dados.lerEstado().entradas[id] ?? [];
    });
  }
  buscarContextoEntradas(id: number): Observable<ContextoEntradasFolha | null> {
    return this.executar(() => {
      const competencia = this.competenciaLocal(id),
        estado = this.dados.lerEstado();
      if (['FECHADA', 'PUBLICADA'].includes(competencia.status))
        return estado.contextosEntradas?.[id] ?? null;
      const fluxo = this.dados.listarFluxos().find((f) => f.nome === competencia.fluxoNome);
      return fluxo ? { fluxo, colaboradores: estado.colaboradoresAtivos } : null;
    });
  }
  salvarEntradas(
    id: number,
    entradas: EntradaVariavelColaborador[],
  ): Observable<EntradaVariavelColaborador[]> {
    return this.executar(() => {
      const competencia = this.exigirEditavel(id);
      const fluxo = this.dados.listarFluxos().find((f) => f.nome === competencia.fluxoNome)!;
      const estado = this.dados.lerEstado();
      const matriculas = new Set<string>();
      const variaveis = fluxo.variaveis.filter((v) => v.tipo === 'ENTRADA' && v.habilitada);
      for (const entrada of entradas) {
        if (
          !estado.colaboradoresAtivos.some((c) => c.matricula === entrada.matricula) ||
          entrada.contratoId !== `demo-${entrada.matricula}`
        )
          throw new Error('Contrato demonstrativo não localizado.');
        if (matriculas.has(entrada.matricula)) throw new Error('Há contratos repetidos na carga.');
        matriculas.add(entrada.matricula);
        for (const v of variaveis) {
          const valor = entrada.valores[v.id];
          if (
            (v.flagObrigatoria && valor === undefined) ||
            (valor !== undefined && !Number.isFinite(valor))
          )
            throw new Error(`${v.nome}: informe um número válido para ${entrada.matricula}.`);
        }
        if (Object.keys(entrada.valores).some((id) => !variaveis.some((v) => v.id === id)))
          throw new Error('A carga contém variáveis não habilitadas neste fluxo.');
      }
      estado.entradas[id] = structuredClone(entradas);
      this.invalidarCalculo(estado, id);
      this.registrarUpload(estado, id, 'ENTRADAS', entradas.length);
      this.dados.salvarEstado(estado);
      return entradas;
    });
  }
  listarUploads(id: number) {
    return this.executar(() =>
      this.dados.lerEstado().uploads.filter((u) => u.competenciaId === id),
    );
  }
  listarHistorico(id: number) {
    return this.executar(() =>
      this.dados
        .lerEstado()
        .historico.filter((e) => e.competenciaId === id)
        .reverse(),
    );
  }

  private executar<T>(local: () => T): Observable<T> {
    return defer(() => {
      this.conferirSessao();
      return of(structuredClone(local()));
    });
  }
  private conferirSessao(): void {
    if (this.keycloak && this.conta !== (this.keycloak.subject ?? null)) {
      this.vincularConta(this.keycloak.subject ?? null);
      throw new Error('A sessão mudou. Selecione novamente o modo da folha.');
    }
    if (this.modo() !== 'DEMONSTRACAO')
      throw new Error(
        'A API de folha ainda não está definida. Selecione a demonstração para validar as interfaces.',
      );
  }
  private exigirGestor(): void {
    if (!this.keycloak?.resourceAccess?.['spring-backend']?.roles?.includes('GESTOR_RH'))
      throw new Error('Esta operação exige o perfil Gestor de RH.');
  }
  private competenciaLocal(id: number): CompetenciaFolha {
    const competencia = this.dados.lerEstado().competencias.find((c) => c.id === id);
    if (!competencia) throw new Error('Competência não localizada.');
    return competencia;
  }
  private exigirEditavel(id: number): CompetenciaFolha {
    const c = this.competenciaLocal(id);
    if (!competenciaEditavel(c.status))
      throw new Error('A competência está bloqueada para alterações.');
    if (!this.dados.listarFluxos().some((f) => f.nome === c.fluxoNome && f.habilitado))
      throw new Error('O fluxo está desabilitado.');
    return c;
  }
  private invalidarCalculo(estado: FolhaLocalState, id: number): void {
    estado.calculos[id] = [];
    estado.competencias = estado.competencias.map((c) =>
      c.id === id
        ? { ...c, status: 'ABERTA', totalBrutoLiquidado: 0, quantidadeContratosCalculados: 0 }
        : c,
    );
  }
  private registrarHistorico(
    estado: FolhaLocalState,
    acao: string,
    alvo: string,
    competenciaId?: number,
    justificativa?: string,
  ): void {
    estado.historico.push({
      id: crypto.randomUUID(),
      dataHora: new Date().toISOString(),
      acao,
      alvo,
      competenciaId,
      justificativa,
    });
  }
  private registrarUpload(
    estado: FolhaLocalState,
    id: number,
    origem: 'JORNADA' | 'ENTRADAS',
    quantidadeColaboradores: number,
  ): void {
    estado.uploads.push({
      id: crypto.randomUUID(),
      competenciaId: id,
      origem,
      horario: new Date().toISOString(),
      quantidadeColaboradores,
      responsavel: 'Operador da demonstração',
      entradasColaborador: origem === 'ENTRADAS' ? structuredClone(estado.entradas[id] ?? []) : [],
    });
    this.registrarHistorico(estado, 'CARGA_' + origem, this.competenciaLocal(id).fluxoNome, id);
  }
  private validarEventosLocais(id: number, eventos: EventoJornada[]): EventoJornada[] {
    this.exigirEditavel(id);
    const colaboradores = this.dados.lerEstado().colaboradoresAtivos;
    const matriculas = new Set<string>();
    if (!eventos.length) throw new Error('Informe ao menos um evento.');
    return eventos.map((evento) => {
      const colaborador = colaboradores.find((c) => c.matricula === evento.matricula);
      if (!colaborador)
        throw new Error(
          `Erro na linha ${evento.linhaOrigem}: matrícula não localizada na base demonstrativa.`,
        );
      if (matriculas.has(evento.matricula))
        throw new Error(`Erro na linha ${evento.linhaOrigem}: matrícula repetida na carga.`);
      matriculas.add(evento.matricula);
      if (evento.cpf && evento.cpf.replace(/\D/g, '') !== colaborador.cpf.replace(/\D/g, ''))
        throw new Error(`Erro na linha ${evento.linhaOrigem}: CPF não corresponde à matrícula.`);
      const campos = [
        'horasNormais',
        'horasExtras50',
        'horasExtras100',
        'faltasJustificadas',
        'faltasNaoJustificadas',
        'dsr',
        'adicionalNoturno',
      ] as const;
      if (campos.some((campo) => !Number.isFinite(evento[campo]) || evento[campo] < 0))
        throw new Error(`Erro na linha ${evento.linhaOrigem}: quantidade inválida.`);
      return {
        ...evento,
        cpf: colaborador.cpf,
        colaborador: colaborador.nome,
        departamento: colaborador.departamento,
      };
    });
  }
  private resumoLocal(id: number): ResumoCalculoFolha {
    const contratos = this.dados.lerEstado().calculos[id] ?? [];
    const totalProventos = contratos.reduce((t, c) => t + c.totalProventos, 0);
    const totalLiquido = contratos.reduce((t, c) => t + c.liquido, 0);
    const totalEncargosSociais = this.arredondar(totalProventos * 0.28);
    return {
      competencia: this.competenciaLocal(id),
      contratos,
      totais: {
        custoTotalFolha: this.arredondar(totalProventos + totalEncargosSociais),
        totalLiquido: this.arredondar(totalLiquido),
        totalEncargosSociais,
      },
    };
  }
  private arredondar(valor: number): number {
    return Math.round(valor * 100) / 100;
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
}
