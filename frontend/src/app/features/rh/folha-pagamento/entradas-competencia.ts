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
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  FormControl,
  FormRecord,
  ReactiveFormsModule,
  FormsModule,
  Validators,
} from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { combineLatest } from 'rxjs';
import { DialogModule } from 'primeng/dialog';
import { ButtonModule } from 'primeng/button';
import { FolhaPagamentoService } from './folha-pagamento.service';
import {
  ColaboradorFolhaLocal,
  ContextoEntradasFolha,
  CompetenciaFolha,
  competenciaEditavel,
  formatarDataHora,
} from './folha-pagamento.models';
import { EntradaVariavelColaborador, FluxoMotor, UploadFolha } from './motor-folha.models';
import { ModoFolhaComponent } from './modo-folha';
import { importarEntradas } from './entradas-importacao';
import {
  AssistenteContextoService,
  contextoMotor,
} from '../../../core/assistente/assistente-contexto.service';
import { RubricaFolha } from './motor-folha.models';

@Component({
  selector: 'app-entradas-competencia',
  standalone: true,
  imports: [
    ModoFolhaComponent,
    ReactiveFormsModule,
    FormsModule,
    RouterLink,
    DialogModule,
    ButtonModule,
  ],
  templateUrl: './entradas-competencia.html',
  styleUrl: './folha-config.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EntradasCompetenciaComponent {
  private readonly assistente = inject(AssistenteContextoService);
  private readonly rubricasAssistente = signal<RubricaFolha[]>([]);
  readonly service = inject(FolhaPagamentoService);
  private readonly destroyRef = inject(DestroyRef);
  readonly id = Number(inject(ActivatedRoute).snapshot.paramMap.get('competenciaId'));
  readonly competencia = signal<CompetenciaFolha | null>(null);
  readonly fluxo = signal<FluxoMotor | null>(null);
  readonly colaboradores = signal<ContextoEntradasFolha['colaboradores']>([]);
  readonly entradas = signal<EntradaVariavelColaborador[]>([]);
  readonly formatarDataHora = formatarDataHora;
  readonly uploadSelecionado = signal<UploadFolha | null>(null);
  valoresUpload(entrada: EntradaVariavelColaborador): { id: string; valor: number }[] {
    return Object.entries(entrada.valores).map(([id, valor]) => ({ id, valor }));
  }
  readonly uploads = signal<UploadFolha[]>([]);
  readonly alterado = signal(false);
  readonly busca = signal('');
  readonly erro = signal('');
  readonly mensagem = signal('');
  readonly carregando = signal(false);
  readonly contrato = signal<ContextoEntradasFolha['colaboradores'][number] | null>(null);
  readonly form = new FormRecord<FormControl<number | null>>({});
  readonly variaveis = computed(
    () => this.fluxo()?.variaveis.filter((v) => v.tipo === 'ENTRADA' && v.habilitada) ?? [],
  );
  readonly contratuais = computed(
    () => this.fluxo()?.variaveis.filter((v) => v.tipo === 'CONTRATUAL' && v.habilitada) ?? [],
  );
  readonly encerrada = computed(() =>
    ['FECHADA', 'PUBLICADA'].includes(this.competencia()?.status ?? ''),
  );
  readonly colunas = computed(() => {
    const colunas = this.variaveis().map((v) => ({
      id: v.id,
      nome: v.nome,
      flagObrigatoria: v.flagObrigatoria,
    }));
    if (this.encerrada()) {
      for (const entrada of this.entradas())
        for (const id of Object.keys(entrada.valores))
          if (!colunas.some((v) => v.id === id))
            colunas.push({ id, nome: id, flagObrigatoria: false });
    }
    return colunas;
  });
  readonly incompativeis = computed(() =>
    this.encerrada()
      ? []
      : this.entradas().flatMap((e) =>
          Object.entries(e.valores)
            .filter(([id]) => !this.variaveis().some((v) => v.id === id))
            .map(([id, valor]) => ({
              matricula: e.matricula,
              id,
              valor,
              motivo: this.fluxo()?.variaveis.some((v) => v.id === id)
                ? 'Desabilitada ou não é mais uma entrada'
                : 'Removida do fluxo',
            })),
        ),
  );
  readonly somenteLeitura = computed(
    () =>
      !this.competencia() ||
      !competenciaEditavel(this.competencia()!.status) ||
      !this.fluxo()?.habilitado,
  );
  readonly filtrados = computed(() => {
    const linhas: {
      matricula: string;
      nome?: string;
      departamento?: string;
      salarioBase?: number;
    }[] = [...this.colaboradores()];
    if (this.encerrada()) {
      for (const entrada of this.entradas())
        if (!linhas.some((c) => c.matricula === entrada.matricula))
          linhas.push({ matricula: entrada.matricula });
    }
    return linhas.filter((c) =>
      `${c.matricula} ${c.nome ?? ''} ${c.departamento ?? ''}`
        .toLowerCase()
        .includes(this.busca().toLowerCase()),
    );
  });
  constructor() {
    effect(() => {
      const contrato = this.contrato();
      this.assistente.registrar(
        this,
        `entradas:${this.id}:${this.service.modo()}:${contrato?.matricula ?? ''}`,
        () => {
          const valores = { ...this.form.getRawValue() };
          for (const v of this.fluxo()?.variaveis ?? [])
            if (v.tipoContratual === 'SALARIO_BASE')
              valores[v.id] = this.contrato()?.salarioBase ?? null;
          return contextoMotor(this.fluxo(), this.rubricasAssistente(), contrato ? valores : {});
        },
      );
    });
    this.destroyRef.onDestroy(() => this.assistente.liberar(this));
    if (this.service.modo() === 'DEMONSTRACAO') this.carregar();
  }
  carregar(): void {
    this.carregando.set(true);
    combineLatest({
      rubricas: this.service.listarRubricas(),
      competencia: this.service.buscarCompetencia(this.id),
      contexto: this.service.buscarContextoEntradas(this.id),
      entradas: this.service.listarEntradas(this.id),
      uploads: this.service.listarUploads(this.id),
    })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (dados) => {
          this.rubricasAssistente.set(dados.rubricas);
          this.competencia.set(dados.competencia);
          this.fluxo.set(dados.contexto?.fluxo ?? null);
          this.colaboradores.set(dados.contexto?.colaboradores ?? []);
          this.entradas.set(dados.entradas);
          this.uploads.set(dados.uploads);
          this.alterado.set(false);
          this.carregando.set(false);
        },
        error: (e: Error) => {
          this.erro.set(e.message);
          this.carregando.set(false);
        },
      });
  }
  valor(matricula: string, id: string): number | undefined {
    return this.entradas().find((e) => e.matricula === matricula)?.valores[id];
  }
  editar(linha: Pick<ColaboradorFolhaLocal, 'matricula'>): void {
    if (this.somenteLeitura()) return;
    const colaborador = this.colaboradores().find((c) => c.matricula === linha.matricula);
    if (!colaborador) return;
    for (const id of Object.keys(this.form.controls)) this.form.removeControl(id);
    for (const v of this.variaveis())
      this.form.addControl(
        v.id,
        new FormControl(
          this.valor(colaborador.matricula, v.id) ?? null,
          v.flagObrigatoria ? Validators.required : [],
        ),
      );
    this.form.markAsPristine();
    this.contrato.set(colaborador);
    this.erro.set('');
  }
  aplicar(): void {
    if (this.somenteLeitura()) return;
    this.form.markAllAsTouched();
    if (this.form.invalid || !this.contrato()) return;
    const matricula = this.contrato()!.matricula;
    const preservados = Object.fromEntries(
      Object.entries(this.entradas().find((e) => e.matricula === matricula)?.valores ?? {}).filter(
        ([id]) => !this.variaveis().some((v) => v.id === id),
      ),
    );
    const valores = {
      ...preservados,
      ...Object.fromEntries(
        Object.entries(this.form.getRawValue()).filter(
          (entry): entry is [string, number] => entry[1] !== null && Number.isFinite(entry[1]),
        ),
      ),
    };
    const entrada = { matricula, contratoId: `demo-${matricula}`, valores };
    this.entradas.update((entradas) => [
      ...entradas.filter((e) => e.matricula !== matricula),
      entrada,
    ]);
    this.alterado.set(true);
    this.contrato.set(null);
    this.mensagem.set('Entrada aplicada ao rascunho. Salve a carga para confirmar.');
  }
  fecharDialogo(): void {
    if (!this.form.dirty || window.confirm('Descartar as alterações desta entrada?'))
      this.contrato.set(null);
  }
  salvar(): void {
    if (this.somenteLeitura() || !this.alterado()) return;
    if (this.incompativeis().length) {
      this.erro.set('Resolva os valores incompatíveis antes de salvar a carga.');
      return;
    }
    this.service.salvarEntradas(this.id, this.entradas()).subscribe({
      next: () => {
        this.mensagem.set('Carga salva nesta sessão. A prévia de cálculo anterior foi invalidada.');
        this.erro.set('');
        this.carregar();
      },
      error: (e: Error) => this.erro.set(e.message),
    });
  }
  limpar(): void {
    if (!this.somenteLeitura() && this.podeSair()) this.carregar();
  }
  removerIncompativel(matricula: string, id: string): void {
    if (
      this.somenteLeitura() ||
      !this.incompativeis().some((e) => e.matricula === matricula && e.id === id)
    )
      return;
    if (
      !window.confirm(
        `Remover ${id} (${this.valor(matricula, id)}) da carga de ${matricula}? A remoção só será confirmada ao salvar.`,
      )
    )
      return;
    this.entradas.update((entradas) =>
      entradas.map((e) => {
        if (e.matricula !== matricula) return e;
        const valores = { ...e.valores };
        delete valores[id];
        return { ...e, valores };
      }),
    );
    this.alterado.set(true);
    this.erro.set('');
    this.mensagem.set('Valor removido do rascunho. Salve a carga para confirmar.');
  }
  async importar(event: Event): Promise<void> {
    const input = event.target as HTMLInputElement,
      arquivo = input.files?.[0];
    input.value = '';
    if (!arquivo || this.somenteLeitura()) return;
    if (!this.podeSair()) return;
    try {
      if (!/\.(csv|txt)$/i.test(arquivo.name) || arquivo.size > 2 * 1024 * 1024)
        throw new Error('Selecione CSV ou TXT de até 2 MiB.');
      const entradas = importarEntradas(await arquivo.text(), this.variaveis());
      if (this.destroyRef.destroyed || this.service.modo() !== 'DEMONSTRACAO') return;
      if (entradas.some((e) => !this.colaboradores().some((c) => c.matricula === e.matricula)))
        throw new Error('O arquivo contém matrícula não cadastrada na demonstração.');
      if (
        this.incompativeis().length &&
        !window.confirm(
          'Substituir a carga, incluindo os valores incompatíveis listados, pelo arquivo? A alteração só será confirmada ao salvar.',
        )
      )
        return;
      this.entradas.set(entradas);
      this.alterado.set(true);
      this.erro.set('');
      this.mensagem.set('Carga lida. Confira os contratos antes de salvar.');
    } catch (e) {
      this.erro.set(e instanceof Error ? e.message : 'Não foi possível ler o arquivo.');
    }
  }
  podeSair(): boolean {
    return (
      (!this.alterado() && (!this.contrato() || !this.form.dirty)) ||
      window.confirm('Descartar as entradas ainda não salvas?')
    );
  }
  @HostListener('window:beforeunload', ['$event']) antesDeSair(event: BeforeUnloadEvent): void {
    if (this.alterado() || (this.contrato() && this.form.dirty)) {
      event.preventDefault();
      event.returnValue = '';
    }
  }
}
