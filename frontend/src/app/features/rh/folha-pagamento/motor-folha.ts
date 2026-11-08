import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  HostListener,
  computed,
  effect,
  inject,
  signal,
} from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators, FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { DialogModule } from 'primeng/dialog';
import { ButtonModule } from 'primeng/button';
import { FolhaPagamentoService } from './folha-pagamento.service';
import { FluxoMotor, RubricaFolha, TipoVariavel, VariavelMotor } from './motor-folha.models';
import { validarMotor } from './motor-folha.validation';
import { analisarDependencias } from './grafo-dependencias';
import { ModoFolhaComponent } from './modo-folha';
import { MotorGrafoComponent } from './motor-grafo';
import { textoObrigatorio } from '../../../core/forms/input.validators';
import {
  AssistenteContextoService,
  contextoMotor,
} from '../../../core/assistente/assistente-contexto.service';
import {
  analisarExpressao,
  validarExpressoes,
} from '../../../core/assistente/expressao-aritmetica';

@Component({
  selector: 'app-motor-folha',
  standalone: true,
  imports: [
    ModoFolhaComponent,
    MotorGrafoComponent,
    FormsModule,
    ReactiveFormsModule,
    RouterLink,
    DialogModule,
    ButtonModule,
  ],
  templateUrl: './motor-folha.html',
  styleUrl: './folha-config.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MotorFolhaComponent {
  readonly assistente = inject(AssistenteContextoService);
  readonly service = inject(FolhaPagamentoService);
  private readonly fb = inject(FormBuilder);
  readonly fluxos = signal<FluxoMotor[]>([]);
  readonly rubricas = signal<RubricaFolha[]>([]);
  readonly fluxo = signal<FluxoMotor | null>(null);
  readonly original = signal('');
  readonly dialogo = signal<'fluxo' | 'etapa' | 'variavel' | null>(null);
  readonly editandoId = signal<string | null>(null);
  readonly selecionada = signal('');
  readonly lista = signal(false);
  readonly busca = signal('');
  readonly buscaDependencia = signal('');
  readonly filtroTipo = signal('');
  readonly erro = signal('');
  readonly mensagem = signal('');
  readonly formFluxo = this.fb.nonNullable.group({
    nome: ['', [textoObrigatorio, Validators.maxLength(100)]],
    habilitado: true,
  });
  readonly formEtapa = this.fb.nonNullable.group({ id: ['', textoObrigatorio], habilitada: true });
  readonly formVariavel = this.fb.nonNullable.group({
    id: ['', [textoObrigatorio, Validators.pattern(/^[a-z][a-z0-9_]{0,63}$/)]],
    nome: ['', [textoObrigatorio, Validators.maxLength(100)]],
    tipo: this.fb.nonNullable.control<TipoVariavel>('ENTRADA'),
    habilitada: true,
    flagObrigatoria: false,
    flagRubrica: false,
    rubricaId: '',
    etapaId: '',
    expressao: '',
    dependencias: this.fb.nonNullable.control<string[]>([]),
  });
  readonly alterado = computed(
    () => !!this.fluxo() && JSON.stringify(this.fluxo()) !== this.original(),
  );
  readonly diagnosticos = computed(() =>
    this.fluxo() ? validarMotor(this.fluxo()!, this.rubricas()) : [],
  );
  readonly ordem = computed(() =>
    this.fluxo() ? analisarDependencias(this.fluxo()!.variaveis).ordem : [],
  );
  readonly variaveis = computed(
    () =>
      this.fluxo()?.variaveis.filter(
        (v) =>
          (!this.filtroTipo() || v.tipo === this.filtroTipo()) &&
          `${v.id} ${v.nome}`.toLowerCase().includes(this.busca().toLowerCase()),
      ) ?? [],
  );
  readonly opcoesDependencia = computed(() =>
    (this.fluxo()?.variaveis ?? []).filter((v) =>
      `${v.id} ${v.nome}`.toLowerCase().includes(this.buscaDependencia().toLowerCase()),
    ),
  );
  constructor() {
    effect(() => {
      const fluxo = this.fluxo();
      const alvo = this.dialogo() === 'variavel' ? this.editandoId() : this.selecionada();
      this.assistente.registrar(
        this,
        `motor:${this.service.modo()}:${fluxo?.nome ?? ''}:${alvo ?? ''}`,
        () => {
          const contexto = contextoMotor(this.fluxo(), this.rubricas(), {}, alvo || null);
          contexto.origem = 'RASCUNHO';
          // Catálogo é lido novamente a cada envio, incluindo o formulário ainda não aplicado.
          if (this.dialogo() === 'variavel') {
            const v = this.formVariavel.getRawValue();
            if (/^[a-z][a-z0-9_]{0,63}$/.test(v.id)) {
              contexto.variavelAlvo = v.id;
              contexto.variaveis = contexto.variaveis.filter((item) => item.id !== v.id);
              contexto.variaveis.push({
                id: v.id,
                tipo: v.tipo,
                expressao: v.tipo === 'CALCULO' ? v.expressao : '',
                valor: null,
              });
            }
          }
          return contexto;
        },
      );
    });
    inject(DestroyRef).onDestroy(() => this.assistente.liberar(this));
    if (this.service.modo() === 'DEMONSTRACAO') this.carregar();
  }
  carregar(): void {
    this.service.listarRubricas().subscribe({
      next: (r) => this.rubricas.set(r),
      error: (e: Error) => this.erro.set(e.message),
    });
    this.service.listarFluxos().subscribe({
      next: (f) => {
        this.fluxos.set(f);
        this.abrirFluxo(f.find((item) => item.nome === this.fluxo()?.nome) ?? f[0] ?? null);
      },
      error: (e: Error) => this.erro.set(e.message),
    });
  }
  abrirFluxo(fluxo: FluxoMotor | null): void {
    this.fluxo.set(fluxo ? structuredClone(fluxo) : null);
    this.original.set(JSON.stringify(this.fluxo()));
    this.erro.set('');
    this.selecionada.set('');
  }
  trocarFluxo(select: HTMLSelectElement): void {
    if (this.podeSair())
      this.abrirFluxo(this.fluxos().find((f) => f.nome === select.value) ?? null);
    select.value = this.fluxo()?.nome ?? '';
  }
  podeSair(): boolean {
    return (
      (!this.alterado() && !this.formularioPendente()) ||
      window.confirm('Há alterações não salvas no motor. Descartá-las?')
    );
  }
  @HostListener('window:beforeunload', ['$event']) antesDeSair(event: BeforeUnloadEvent): void {
    if (this.alterado() || this.formularioPendente()) {
      event.preventDefault();
      event.returnValue = '';
    }
  }
  private formularioPendente(): boolean {
    return this.dialogo() === 'variavel'
      ? this.formVariavel.dirty
      : this.dialogo() === 'etapa'
        ? this.formEtapa.dirty
        : this.dialogo() === 'fluxo' && this.formFluxo.dirty;
  }
  novoFluxo(): void {
    this.formFluxo.reset({ nome: '', habilitado: true });
    this.editandoId.set(null);
    this.dialogo.set('fluxo');
    this.erro.set('');
  }
  editarFluxo(): void {
    const f = this.fluxo();
    if (!f) return;
    this.formFluxo.reset({ nome: f.nome, habilitado: f.habilitado });
    this.editandoId.set(f.nome);
    this.dialogo.set('fluxo');
    this.erro.set('');
  }
  editarEtapa(id?: string): void {
    const etapa = this.fluxo()?.etapas.find((e) => e.id === id);
    this.formEtapa.reset(
      etapa ?? { id: `etapa_${crypto.randomUUID().slice(0, 8)}`, habilitada: true },
    );
    this.editandoId.set(id ?? null);
    this.dialogo.set('etapa');
    this.erro.set('');
  }
  editarVariavel(id?: string): void {
    this.buscaDependencia.set('');
    const variavel = this.fluxo()?.variaveis.find((v) => v.id === id);
    this.formVariavel.reset({
      id: '',
      nome: '',
      tipo: 'ENTRADA',
      habilitada: true,
      flagObrigatoria: false,
      flagRubrica: false,
      rubricaId: '',
      etapaId: this.fluxo()?.etapas[0]?.id ?? '',
      expressao: '',
      dependencias: [],
      ...variavel,
    });
    this.editandoId.set(id ?? null);
    this.selecionada.set(id ?? '');
    this.dialogo.set('variavel');
    this.erro.set('');
  }
  fecharDialogo(): void {
    if (!this.formularioPendente() || window.confirm('Descartar as alterações deste formulário?'))
      this.dialogo.set(null);
  }
  mudarTipo(): void {
    const tipo = this.formVariavel.controls.tipo.value;
    this.formVariavel.patchValue({
      flagObrigatoria: tipo === 'CONTRATUAL',
      ...(tipo !== 'CALCULO' ? { dependencias: [], expressao: '' } : {}),
    });
  }
  alternarDependencia(id: string, marcada: boolean): void {
    const control = this.formVariavel.controls.dependencias;
    control.setValue(
      marcada ? [...new Set([...control.value, id])] : control.value.filter((v) => v !== id),
    );
    this.formVariavel.markAsDirty();
  }
  aplicar(): void {
    const atual = this.fluxo();
    let candidato = atual ? structuredClone(atual) : null;
    if (this.dialogo() === 'fluxo') {
      this.formFluxo.markAllAsTouched();
      if (this.formFluxo.invalid) {
        this.erro.set('Informe o nome do fluxo.');
        return;
      }
      const value = this.formFluxo.getRawValue();
      const nome = value.nome.trim();
      if (
        !this.editandoId() &&
        this.fluxos().some((f) => f.nome.toLowerCase() === nome.toLowerCase())
      ) {
        this.erro.set('Já existe um fluxo com este nome.');
        return;
      }
      if (!this.editandoId() && !this.podeDescartarFluxo()) return;
      candidato =
        this.editandoId() && candidato
          ? { ...candidato, habilitado: value.habilitado }
          : { nome, habilitado: value.habilitado, revisao: 0, etapas: [], variaveis: [] };
    } else if (this.dialogo() === 'etapa' && candidato) {
      this.formEtapa.markAllAsTouched();
      if (this.formEtapa.invalid) return;
      const etapa = this.formEtapa.getRawValue();
      if (!this.editandoId() && candidato.etapas.some((e) => e.id === etapa.id)) {
        this.erro.set('Identificador de etapa repetido.');
        return;
      }
      candidato.etapas = [...candidato.etapas.filter((e) => e.id !== this.editandoId()), etapa];
    } else if (this.dialogo() === 'variavel' && candidato) {
      this.formVariavel.markAllAsTouched();
      if (this.formVariavel.invalid) {
        this.erro.set(
          'Preencha o nome e um identificador válido (letras minúsculas, números e sublinhado).',
        );
        return;
      }
      const value = this.formVariavel.getRawValue();
      if (!this.editandoId() && candidato.variaveis.some((v) => v.id === value.id)) {
        this.erro.set('Identificador de variável repetido.');
        return;
      }
      const variavel: VariavelMotor = {
        ...value,
        nome: value.nome.trim(),
        flagObrigatoria:
          value.tipo === 'CONTRATUAL' || (value.tipo === 'ENTRADA' && value.flagObrigatoria),
        tipoContratual: value.tipo === 'CONTRATUAL' ? 'SALARIO_BASE' : undefined,
        etapaId: value.tipo === 'CALCULO' ? value.etapaId : undefined,
        expressao: value.tipo === 'CALCULO' ? value.expressao.trim() : '',
        dependencias: [],
        rubricaId: value.flagRubrica ? value.rubricaId : undefined,
      };
      candidato.variaveis = [
        ...candidato.variaveis.filter((v) => v.id !== this.editandoId()),
        variavel,
      ];
      if (variavel.tipo === 'CALCULO') {
        try {
          variavel.dependencias = analisarExpressao(
            variavel.expressao,
            new Set(candidato.variaveis.filter((v) => v.habilitada).map((v) => v.id)),
          ).dependencias;
          validarExpressoes(candidato.variaveis.filter((v) => v.habilitada));
        } catch (e) {
          this.erro.set(e instanceof Error ? e.message : 'Expressão inválida.');
          return;
        }
      }
    }
    if (!candidato) return;
    const erros = validarMotor(candidato, this.rubricas(), this.vinculosPendentes());
    if (erros.length) {
      this.erro.set(erros.join(' '));
      return;
    }
    this.fluxo.set(candidato);
    this.dialogo.set(null);
    this.erro.set('');
    this.mensagem.set(
      'Alteração aplicada ao rascunho. Salve o fluxo para disponibilizá-la nesta sessão.',
    );
  }
  private podeDescartarFluxo(): boolean {
    return (
      !this.alterado() || window.confirm('Descartar o rascunho do fluxo atual para criar outro?')
    );
  }
  private vinculosPendentes(): string[] {
    return (this.fluxo()?.variaveis ?? [])
      .filter(
        (v) =>
          v.flagRubrica &&
          !(this.dialogo() === 'variavel' && v.id === this.editandoId()) &&
          !this.rubricas().some((r) => r.id === v.rubricaId && r.habilitada),
      )
      .map((v) => v.id);
  }
  conectar(aresta: { origem: string; destino: string }): void {
    const fluxo = structuredClone(this.fluxo()!);
    const alvo = fluxo.variaveis.find((v) => v.id === aresta.destino);
    if (!alvo || alvo.tipo !== 'CALCULO') return;
    alvo.dependencias = [...new Set([...alvo.dependencias, aresta.origem])];
    const erros = validarMotor(fluxo, this.rubricas(), this.vinculosPendentes());
    if (erros.length) {
      this.erro.set(erros.join(' '));
      return;
    }
    this.fluxo.set(fluxo);
    this.erro.set('');
  }
  removerVariavel(id: string): void {
    const fluxo = this.fluxo();
    if (!fluxo) return;
    if (fluxo.variaveis.some((v) => v.dependencias.includes(id))) {
      this.erro.set('Remova primeiro as referências nos cálculos consumidores.');
      return;
    }
    if (window.confirm('Remover esta variável do rascunho? O histórico encerrado será preservado.'))
      this.fluxo.set({ ...fluxo, variaveis: fluxo.variaveis.filter((v) => v.id !== id) });
  }
  removerEtapa(id: string): void {
    const fluxo = this.fluxo();
    if (!fluxo) return;
    if (fluxo.variaveis.some((v) => v.etapaId === id)) {
      this.erro.set('Mova ou remova os cálculos desta etapa antes de removê-la.');
      return;
    }
    if (window.confirm('Remover a etapa vazia do rascunho?'))
      this.fluxo.set({ ...fluxo, etapas: fluxo.etapas.filter((e) => e.id !== id) });
  }
  salvar(): void {
    const fluxo = this.fluxo();
    if (!fluxo || this.diagnosticos().length) return;
    this.service.salvarFluxo(fluxo).subscribe({
      next: (f) => {
        this.abrirFluxo(f);
        this.mensagem.set(
          'Fluxo salvo nesta sessão. A validação local verifica a estrutura; o cálculo fiscal depende do backend.',
        );
        this.carregar();
      },
      error: (e: Error) => this.erro.set(e.message),
    });
  }
  descartar(): void {
    if (this.podeSair())
      this.abrirFluxo(
        this.fluxos().find((f) => f.nome === this.fluxo()?.nome) ?? this.fluxos()[0] ?? null,
      );
  }
  nomeVariavel(id: string): string {
    return this.fluxo()?.variaveis.find((v) => v.id === id)?.nome ?? id;
  }
  quantidadeCalculos(id: string): number {
    return this.fluxo()?.variaveis.filter((v) => v.etapaId === id).length ?? 0;
  }
}
