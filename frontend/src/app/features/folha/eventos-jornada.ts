import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { MessageModule } from 'primeng/message';
import { TableModule } from 'primeng/table';
import { TagModule } from 'primeng/tag';
import { Subscription, filter, finalize, forkJoin, switchMap, take, timer } from 'rxjs';

import { ColaboradoresApiService } from '../../core/services/colaboradores-api.service';
import { FolhaApiService } from './folha-api.service';
import {
  CompetenciaResponse,
  rotuloStatusCompetencia,
  rotuloStatusUpload,
  UploadDetalheResponse,
  UploadResponse,
  VariavelResponse,
  anoMes,
  lerAnoMes,
  mensagemDaApi,
  rotuloCompetencia,
  severidadeCompetencia,
  severidadeUpload,
} from './folha-api.models';
import { ResultadoImportacao, importarEventosJornada, modeloCsv } from './eventos-jornada-csv';

/** Intervalo da consulta ao upload enquanto o cálculo roda em segundo plano. */
export const INTERVALO_ACOMPANHAMENTO_MS = 2000;

@Component({
  selector: 'app-eventos-jornada',
  imports: [RouterLink, ButtonModule, MessageModule, TableModule, TagModule],
  templateUrl: './eventos-jornada.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EventosJornadaComponent {
  private readonly api = inject(FolhaApiService);
  private readonly colaboradoresApi = inject(ColaboradoresApiService);
  private readonly destroyRef = inject(DestroyRef);
  readonly referencia = lerAnoMes(inject(ActivatedRoute).snapshot.paramMap.get('anoMes'));

  readonly competencia = signal<CompetenciaResponse | null>(null);
  readonly variaveis = signal<VariavelResponse[]>([]);
  readonly uploads = signal<UploadResponse[]>([]);
  /** O CSV precisa trazer todas estas matrículas. */
  readonly matriculasAtivas = signal<string[]>([]);
  readonly detalhe = signal<UploadDetalheResponse | null>(null);
  readonly importacao = signal<ResultadoImportacao | null>(null);
  readonly nomeArquivo = signal('');
  readonly carregando = signal(true);
  readonly enviando = signal(false);
  readonly acompanhando = signal<UploadResponse | null>(null);
  readonly mensagemErro = signal('');

  readonly entradas = computed(() => this.variaveis().filter((v) => v.tipo === 'ENTRADA'));
  /** FECHADA e PUBLICADA não aceitam uploads: a tela vira só consulta. */
  readonly aceitaUploads = computed(() => {
    const status = this.competencia()?.status;
    return status === 'ABERTA' || status === 'CALCULADA';
  });
  readonly colunasDetalhe = computed(() => this.entradas().map((v) => v.nome));

  readonly rotuloCompetencia = rotuloCompetencia;
  readonly rotuloStatusCompetencia = rotuloStatusCompetencia;
  readonly rotuloStatusUpload = rotuloStatusUpload;
  readonly severidadeCompetencia = severidadeCompetencia;
  readonly severidadeUpload = severidadeUpload;

  private acompanhamento?: Subscription;

  constructor() {
    if (!this.referencia) {
      this.carregando.set(false);
      this.mensagemErro.set('Competência inválida.');
      return;
    }
    this.carregar();
  }

  carregar(): void {
    const referencia = this.referencia!;
    this.carregando.set(true);
    forkJoin({
      competencia: this.api.buscarCompetencia(referencia),
      variaveis: this.api.listarVariaveis(),
      uploads: this.api.listarUploads(referencia),
      colaboradores: this.colaboradoresApi.listarAtivos(),
    })
      .pipe(
        finalize(() => this.carregando.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: ({ competencia, variaveis, uploads, colaboradores }) => {
          this.competencia.set(competencia);
          this.matriculasAtivas.set(
            colaboradores.map((colaborador) => colaborador.matricula).sort(),
          );
          this.variaveis.set(variaveis);
          this.uploads.set(uploads);
          const emCalculo = uploads.find((upload) => upload.status === 'CALCULANDO');
          if (emCalculo) {
            this.acompanhar(emCalculo);
          }
        },
        error: (erro: unknown) =>
          this.mensagemErro.set(mensagemDaApi(erro, 'Não foi possível carregar a competência.')),
      });
  }

  baixarModelo(): void {
    const arquivo = new Blob([modeloCsv(this.variaveis(), this.matriculasAtivas())], {
      type: 'text/csv;charset=utf-8',
    });
    const url = URL.createObjectURL(arquivo);
    const link = document.createElement('a');
    link.href = url;
    link.download = `eventos-jornada-${this.anoMesTexto()}.csv`;
    link.click();
    URL.revokeObjectURL(url);
  }

  async selecionarArquivo(evento: Event): Promise<void> {
    const entrada = evento.target as HTMLInputElement;
    const arquivo = entrada.files?.[0];
    entrada.value = '';
    if (!arquivo) {
      return;
    }
    this.mensagemErro.set('');
    this.nomeArquivo.set(arquivo.name);
    const conteudo = await arquivo.text();
    this.importacao.set(
      importarEventosJornada(conteudo, this.variaveis(), this.matriculasAtivas()),
    );
  }

  descartarArquivo(): void {
    this.importacao.set(null);
    this.nomeArquivo.set('');
  }

  enviar(): void {
    const importacao = this.importacao();
    if (!importacao || importacao.erros.length || !importacao.itens.length || this.enviando()) {
      return;
    }
    this.enviando.set(true);
    this.mensagemErro.set('');
    this.api
      .enviarUpload(this.referencia!, importacao.itens)
      .pipe(
        finalize(() => this.enviando.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (upload) => {
          this.descartarArquivo();
          this.uploads.update((lista) => [upload, ...lista]);
          if (upload.status === 'CALCULANDO') {
            this.acompanhar(upload);
          } else {
            this.atualizarCompetencia();
          }
        },
        error: (erro: unknown) =>
          this.mensagemErro.set(
            mensagemDaApi(erro, 'Não foi possível enviar os eventos de jornada.'),
          ),
      });
  }

  verDetalhe(upload: UploadResponse): void {
    this.api
      .buscarUpload(this.referencia!, upload.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (detalhe) => this.detalhe.set(detalhe),
        error: (erro: unknown) =>
          this.mensagemErro.set(mensagemDaApi(erro, 'Não foi possível abrir o upload.')),
      });
  }

  valorDetalhe(entradas: Record<string, number>, variavel: string): string {
    return Object.hasOwn(entradas, variavel) ? String(entradas[variavel]) : '—';
  }

  valorPrevia(valores: Record<string, number | null>, variavel: string): string {
    const valor = valores[variavel];
    return valor === null || valor === undefined ? '' : String(valor);
  }

  formatarHorario(horario: string): string {
    return new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' }).format(
      new Date(horario),
    );
  }

  private acompanhar(upload: UploadResponse): void {
    this.acompanhamento?.unsubscribe();
    this.acompanhando.set(upload);
    this.acompanhamento = timer(INTERVALO_ACOMPANHAMENTO_MS, INTERVALO_ACOMPANHAMENTO_MS)
      .pipe(
        switchMap(() => this.api.buscarUpload(this.referencia!, upload.id)),
        filter((detalhe) => detalhe.upload.status !== 'CALCULANDO'),
        take(1),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: ({ upload: final }) => {
          this.acompanhando.set(null);
          this.uploads.update((lista) =>
            lista.map((item) => (item.id === final.id ? final : item)),
          );
          this.atualizarCompetencia();
        },
        error: (erro: unknown) => {
          this.acompanhando.set(null);
          this.mensagemErro.set(mensagemDaApi(erro, 'Não foi possível acompanhar o cálculo.'));
        },
      });
  }

  private atualizarCompetencia(): void {
    this.api
      .buscarCompetencia(this.referencia!)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (competencia) => this.competencia.set(competencia) });
  }

  private anoMesTexto(): string {
    return anoMes(this.referencia!);
  }
}
