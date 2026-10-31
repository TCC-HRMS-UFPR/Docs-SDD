import {
  ChangeDetectionStrategy,
  Component,
  HostListener,
  ViewEncapsulation,
  computed,
  effect,
  inject,
  input,
  output,
  signal,
  untracked,
  viewChild,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  FCanvasComponent,
  FCreateConnectionEvent,
  FFlowModule,
  FZoomDirective,
} from '@foblex/flow';
import {
  CalculoContratoFolha,
  CompetenciaFolha,
  competenciaEditavel,
} from './folha-pagamento.models';
import { FolhaPagamentoService } from './folha-pagamento.service';
import {
  Alias,
  DefinicaoFluxo,
  EtapaFluxo,
  ExecucaoFluxo,
  ORIGENS,
  PosicaoEtapa,
  TipoEtapa,
  aliasesExpressao,
  definicaoDemonstracao,
  executarFluxo,
  organizarFluxo,
  validarFluxo,
} from './fluxo-calculo';

@Component({
  selector: 'app-fluxo-folha',
  standalone: true,
  imports: [FormsModule, FFlowModule],
  templateUrl: './fluxo-folha.html',
  styleUrl: './fluxo-folha.css',
  encapsulation: ViewEncapsulation.None,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FluxoFolhaComponent {
  readonly competencia = input.required<CompetenciaFolha>();
  readonly calculo = input.required<CalculoContratoFolha>();
  readonly bloqueado = input(false);
  readonly fechar = output<void>();
  private readonly service = inject(FolhaPagamentoService);
  readonly canvas = viewChild(FCanvasComponent);
  readonly zoom = viewChild(FZoomDirective);
  readonly definicao = signal(definicaoDemonstracao());
  readonly posicoes = signal(organizarFluxo(this.definicao()));
  readonly selecionada = signal('liquido');
  readonly execucao = signal<ExecucaoFluxo | null>(null);
  readonly previaRascunho = signal(false);
  readonly lista = signal(false);
  readonly mensagem = signal('');
  readonly erro = signal('');
  readonly formularioAlterado = signal(false);
  readonly guardado = signal('');
  readonly origens = ORIGENS;
  readonly tipos: TipoEtapa[] = [
    'ENTRADA',
    'VARIAVEL',
    'OPERACAO',
    'EXPRESSAO',
    'PROVENTO',
    'DESCONTO',
    'RESULTADO',
  ];
  readonly rotulos: Record<TipoEtapa, string> = {
    ENTRADA: 'Entrada',
    VARIAVEL: 'Variável',
    OPERACAO: 'Operação',
    EXPRESSAO: 'Expressão',
    PROVENTO: 'Provento',
    DESCONTO: 'Desconto',
    RESULTADO: 'Resultado',
  };
  readonly editavel = computed(
    () =>
      this.service.modo() === 'DEMONSTRACAO' &&
      competenciaEditavel(this.competencia().status) &&
      !this.bloqueado(),
  );
  readonly validacao = computed(() => validarFluxo(this.definicao()));
  readonly definicaoOriginal = computed(
    () =>
      JSON.stringify(this.definicao().etapas) === JSON.stringify(definicaoDemonstracao().etapas),
  );
  readonly possuiErros = computed(() =>
    this.validacao().diagnosticos.some((d) => d.nivel === 'erro'),
  );
  readonly alterado = computed(
    () => this.formularioAlterado() || this.serializar() !== this.guardado(),
  );
  readonly etapa = computed(() => this.definicao().etapas.find((e) => e.id === this.selecionada()));
  readonly conexoes = computed(() =>
    this.definicao().etapas.flatMap((e) =>
      Object.entries(e.referencias).map(([alias, origem]) => ({
        id: `${e.id}_${alias}`,
        origem,
        destino: e.id,
        alias,
      })),
    ),
  );
  readonly consumidores = computed(() =>
    this.definicao().etapas.filter((e) =>
      Object.values(e.referencias).includes(this.selecionada()),
    ),
  );
  readonly diagnosticos = computed(() => [
    ...this.validacao().diagnosticos,
    ...(this.execucao()?.diagnosticos.filter((d) => d.nivel === 'erro') ?? []),
  ]);
  readonly etapasComErro = computed(
    () =>
      new Set(
        this.diagnosticos()
          .filter((d) => d.nivel === 'erro')
          .map((d) => d.etapaId),
      ),
  );
  formulario: EtapaFluxo = structuredClone(this.definicao().etapas[12]);
  novoTipo: TipoEtapa = 'VARIAVEL';
  private contextoAtual = '';
  private ajustar = true;
  private readonly moeda = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });
  private readonly numero = new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 6 });

  constructor() {
    effect(() => {
      const competencia = this.competencia(),
        calculo = this.calculo();
      untracked(() => {
        const contexto = `${competencia.id}:${competencia.status}`;
        if (this.contextoAtual !== contexto) {
          this.contextoAtual = contexto;
          const salvo = competenciaEditavel(competencia.status)
            ? this.service.buscarRascunho(competencia.id)
            : null;
          this.definicao.set(salvo?.definicao ?? definicaoDemonstracao());
          this.posicoes.set(salvo?.posicoes ?? organizarFluxo(this.definicao()));
          this.guardado.set(this.serializar());
          this.carregarFormulario('liquido');
          this.ajustar = true;
        }
        const original =
          JSON.stringify(this.definicao().etapas) ===
          JSON.stringify(definicaoDemonstracao().etapas);
        this.execucao.set(
          original && calculo.detalhamento?.versao === 1 ? calculo.detalhamento.execucao : null,
        );
        this.previaRascunho.set(false);
      });
    });
  }
  @HostListener('window:beforeunload', ['$event'])
  antesDeSair(event: BeforeUnloadEvent): void {
    if (this.alterado()) {
      event.preventDefault();
      event.returnValue = '';
    }
  }
  podeSair(): boolean {
    return (
      !this.alterado() ||
      window.confirm('Há alterações de rascunho não guardadas. Descartar essas alterações?')
    );
  }
  solicitarFechamento(): void {
    if (this.podeSair()) this.fechar.emit();
  }
  selecionar(id: string): void {
    if (
      this.formularioAlterado() &&
      !window.confirm('Descartar as alterações ainda não aplicadas desta etapa?')
    )
      return;
    this.carregarFormulario(id);
    this.canvas()?.centerGroupOrNode(id, false);
  }
  selecionarPorSeletor(seletor: HTMLSelectElement): void {
    this.selecionar(seletor.value);
    seletor.value = this.selecionada();
  }
  private carregarFormulario(id: string): void {
    const etapa = this.definicao().etapas.find((e) => e.id === id) ?? this.definicao().etapas[0];
    this.selecionada.set(etapa.id);
    this.formulario = structuredClone(etapa);
    this.formularioAlterado.set(false);
  }
  aliases(etapa: EtapaFluxo): Alias[] {
    try {
      return aliasesExpressao(etapa.expressao);
    } catch {
      return [];
    }
  }
  valor(etapa: EtapaFluxo): string {
    const valor = this.execucao()?.valores[etapa.id];
    return valor === undefined
      ? 'Sem resultado desta definição'
      : etapa.unidade === 'MOEDA'
        ? this.moeda.format(valor)
        : this.numero.format(valor);
  }
  nome(id: string): string {
    return this.definicao().etapas.find((e) => e.id === id)?.nome ?? id;
  }
  origemAlterada(): void {
    this.formulario.unidade =
      ORIGENS.find((o) => o.id === this.formulario.origem)?.unidade ?? 'NUMERO';
    this.formularioAlterado.set(true);
  }
  aplicar(): void {
    if (!this.editavel()) return;
    const etapa = structuredClone(this.formulario);
    try {
      if (!etapa.nome.trim()) throw new Error('Informe o nome da etapa.');
      if (!['ENTRADA', 'VARIAVEL'].includes(etapa.tipo)) {
        const usados = aliasesExpressao(etapa.expressao);
        etapa.referencias = Object.fromEntries(
          Object.entries(etapa.referencias).filter(([alias]) => usados.includes(alias as Alias)),
        );
      } else etapa.referencias = {};
      this.atualizar(this.definicao().etapas.map((e) => (e.id === etapa.id ? etapa : e)));
      this.carregarFormulario(etapa.id);
    } catch (error) {
      this.erro.set(error instanceof Error ? error.message : 'Etapa inválida.');
    }
  }
  cancelarEdicao(): void {
    this.carregarFormulario(this.selecionada());
    this.erro.set('');
  }
  adicionar(): void {
    if (!this.editavel() || this.definicao().etapas.length >= 100) return;
    if (
      this.formularioAlterado() &&
      !window.confirm('Descartar as alterações ainda não aplicadas desta etapa?')
    )
      return;
    const etapa: EtapaFluxo = {
      id: `local_${crypto.randomUUID().replaceAll('-', '')}`,
      nome: `Nova ${this.rotulos[this.novoTipo].toLocaleLowerCase('pt-BR')}`,
      tipo: this.novoTipo,
      unidade: this.novoTipo === 'ENTRADA' || this.novoTipo === 'VARIAVEL' ? 'NUMERO' : 'MOEDA',
      origem: 'horasNormais',
      valor: 0,
      expressao: this.novoTipo === 'ENTRADA' || this.novoTipo === 'VARIAVEL' ? '' : 'a',
      referencias: {},
      arredondar: false,
    };
    this.atualizar([...this.definicao().etapas, etapa]);
    this.posicoes.update((p) => ({
      ...p,
      [etapa.id]: { x: 300, y: this.definicao().etapas.length * 50 },
    }));
    this.carregarFormulario(etapa.id);
    this.mensagem.set(
      'Etapa local adicionada. Configure suas entradas; ela não cria uma rubrica no catálogo.',
    );
  }
  conectar(origem: string, destino: string, alias: Alias): void {
    if (!this.editavel()) return;
    const etapas = structuredClone(this.definicao().etapas);
    const alvo = etapas.find((e) => e.id === destino);
    if (!alvo || !this.aliases(alvo).includes(alias)) return;
    if (origem) alvo.referencias[alias] = origem;
    else delete alvo.referencias[alias];
    const candidato = { ...this.definicao(), etapas };
    const erros = validarFluxo(candidato).diagnosticos.filter((d) => d.nivel === 'erro');
    if (
      origem &&
      erros.some(
        (d) =>
          d.mensagem.includes('ciclo') ||
          (d.etapaId === destino && !d.mensagem.startsWith('Conecte a entrada')),
      )
    ) {
      this.erro.set(erros.map((d) => d.mensagem).join(' '));
      return;
    }
    this.atualizar(etapas);
    this.carregarFormulario(this.selecionada());
  }
  criarConexao(event: FCreateConnectionEvent): void {
    if (!event.targetId) return;
    if (this.formularioAlterado()) {
      this.erro.set('Aplique ou cancele a edição da etapa antes de conectar.');
      return;
    }
    const [destino, alias] = event.targetId.split(':');
    this.conectar(event.sourceId.replace(':saida', ''), destino, alias as Alias);
  }
  conectarPorSeletor(seletor: HTMLSelectElement, destino: string, alias: Alias): void {
    this.conectar(seletor.value, destino, alias);
    seletor.value = this.definicao().etapas.find((e) => e.id === destino)?.referencias[alias] ?? '';
  }
  remover(): void {
    if (!this.editavel()) return;
    if (this.consumidores().length) {
      this.erro.set('Desconecte primeiro as entradas dos consumidores listados abaixo.');
      return;
    }
    const etapa = this.etapa();
    if (this.definicao().etapas.length <= 1) return;
    if (!etapa || !window.confirm(`Remover a etapa “${etapa.nome}”?`)) return;
    this.atualizar(this.definicao().etapas.filter((e) => e.id !== etapa.id));
    this.posicoes.update((p) => {
      const copia = { ...p };
      delete copia[etapa.id];
      return copia;
    });
    this.carregarFormulario(this.definicao().etapas[0]?.id ?? '');
  }
  simular(): void {
    if (!this.editavel() || this.formularioAlterado() || this.possuiErros()) return;
    const detalhe = this.calculo().detalhamento;
    if (!detalhe) {
      this.erro.set('Recalcule a competência para registrar as entradas da demonstração.');
      return;
    }
    this.execucao.set(executarFluxo(this.definicao(), detalhe.entradas));
    this.previaRascunho.set(true);
    this.mensagem.set(
      'Prévia do rascunho atualizada. A tabela mantém os valores da execução original.',
    );
  }
  guardar(): void {
    if (!this.editavel() || this.formularioAlterado()) return;
    try {
      this.service.guardarRascunho(this.competencia().id, {
        definicao: this.definicao(),
        posicoes: this.posicoes(),
      });
      this.guardado.set(this.serializar());
      this.mensagem.set(
        'Rascunho guardado nesta sessão, para esta conta e competência. Recarregar a página encerra a sessão.',
      );
      this.erro.set('');
    } catch (error) {
      this.erro.set(error instanceof Error ? error.message : 'Não foi possível guardar.');
    }
  }
  restaurar(): void {
    if (
      !this.editavel() ||
      !window.confirm('Restaurar a definição de exemplo e descartar as alterações deste rascunho?')
    )
      return;
    this.definicao.set(definicaoDemonstracao());
    this.posicoes.set(organizarFluxo(this.definicao()));
    this.execucao.set(this.calculo().detalhamento?.execucao ?? null);
    this.previaRascunho.set(false);
    this.carregarFormulario('liquido');
    this.erro.set('');
    this.mensagem.set(
      'Definição de exemplo restaurada. Guarde para substituir o rascunho da sessão.',
    );
    this.ajustar = true;
  }
  mover(id: string, posicao: PosicaoEtapa): void {
    if (!this.editavel() || !Number.isFinite(posicao.x) || !Number.isFinite(posicao.y)) return;
    this.posicoes.update((p) => ({ ...p, [id]: posicao }));
  }
  organizar(): void {
    if (this.editavel()) this.posicoes.set(organizarFluxo(this.definicao()));
    this.ajustar = true;
  }
  alternarVista(): void {
    this.lista.set(!this.lista());
    this.ajustar = true;
  }
  carregado(): void {
    if (this.ajustar) {
      this.canvas()?.fitToScreen({ x: 24, y: 24 }, false, false, 1);
      this.ajustar = false;
    }
  }
  private atualizar(etapas: EtapaFluxo[]): void {
    this.definicao.update((d) => ({ ...d, revisao: d.revisao + 1, etapas }));
    this.execucao.set(null);
    this.previaRascunho.set(false);
    this.mensagem.set('Definição alterada. Simule novamente para obter os valores desta revisão.');
    this.erro.set('');
  }
  private serializar(): string {
    return JSON.stringify({ definicao: this.definicao(), posicoes: this.posicoes() });
  }
}
