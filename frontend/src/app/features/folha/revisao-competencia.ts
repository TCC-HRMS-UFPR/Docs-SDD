import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, ValidatorFn } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { MessageModule } from 'primeng/message';
import { TableModule } from 'primeng/table';
import { TagModule } from 'primeng/tag';
import { TextareaModule } from 'primeng/textarea';
import { Observable, finalize, forkJoin, of } from 'rxjs';

import { AuthService } from '../../core/services/auth.service';
import { FolhaApiService } from './folha-api.service';
import {
  CompetenciaResponse,
  FolhaPagamentoResponse,
  rotuloStatusCompetencia,
  rotuloStatusUpload,
  StatusCompetencia,
  UploadResponse,
  ValorCalculadoResponse,
  formatarMoeda,
  lerAnoMes,
  mensagemDaApi,
  rotuloCompetencia,
  severidadeCompetencia,
  severidadeUpload,
} from './folha-api.models';
import { rotuloVariavel } from './rotulo-variavel';

export const JUSTIFICATIVA_MINIMA = 20;
export const JUSTIFICATIVA_MAXIMA = 500;

// Mesma regra do backend: conta o texto sem os espaços das pontas.
const tamanhoSemEspacos: ValidatorFn = (control) => {
  const tamanho = String(control.value ?? '').trim().length;
  return tamanho >= JUSTIFICATIVA_MINIMA && tamanho <= JUSTIFICATIVA_MAXIMA
    ? null
    : { tamanhoJustificativa: true };
};

type Acao = 'FECHAR' | 'PUBLICAR' | 'DESPUBLICAR' | 'REABRIR';

const DESTINO: Record<Acao, StatusCompetencia> = {
  FECHAR: 'FECHADA',
  PUBLICAR: 'PUBLICADA',
  DESPUBLICAR: 'FECHADA',
  REABRIR: 'CALCULADA',
};

const SUCESSO: Record<Acao, string> = {
  FECHAR: 'Competência fechada: novos envios estão bloqueados.',
  PUBLICAR: 'Folhas publicadas para os colaboradores.',
  DESPUBLICAR: 'Publicação desfeita: os colaboradores deixam de ver estas folhas.',
  REABRIR: 'Competência reaberta para novos envios.',
};

@Component({
  selector: 'app-revisao-competencia',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    ButtonModule,
    DialogModule,
    MessageModule,
    TableModule,
    TagModule,
    TextareaModule,
  ],
  templateUrl: './revisao-competencia.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class RevisaoCompetenciaComponent {
  private readonly api = inject(FolhaApiService);
  private readonly destroyRef = inject(DestroyRef);
  readonly referencia = lerAnoMes(inject(ActivatedRoute).snapshot.paramMap.get('anoMes'));
  /** Esconde as ações; o backend também as recusa a quem não é GESTOR_RH. */
  readonly gestorRh = inject(AuthService).hasAnyRole('GESTOR_RH');

  readonly competencia = signal<CompetenciaResponse | null>(null);
  readonly uploads = signal<UploadResponse[]>([]);
  readonly uploadExibido = signal<number | null>(null);
  readonly folhas = signal<FolhaPagamentoResponse[]>([]);
  readonly folhaAberta = signal<string | null>(null);
  readonly carregando = signal(true);
  readonly processando = signal(false);
  readonly dialogoReabertura = signal(false);
  readonly mensagemSucesso = signal('');
  readonly mensagemErro = signal('');

  readonly justificativa = inject(FormBuilder).nonNullable.control('', tamanhoSemEspacos);

  readonly totais = computed(() =>
    this.folhas().reduce(
      (soma, folha) => ({
        proventos: soma.proventos + folha.totalProventos,
        descontos: soma.descontos + folha.totalDescontos,
        liquido: soma.liquido + folha.salarioLiquido,
      }),
      { proventos: 0, descontos: 0, liquido: 0 },
    ),
  );
  readonly status = computed(() => this.competencia()?.status ?? null);

  readonly rotuloCompetencia = rotuloCompetencia;
  readonly rotuloStatusCompetencia = rotuloStatusCompetencia;
  readonly rotuloStatusUpload = rotuloStatusUpload;
  readonly severidadeCompetencia = severidadeCompetencia;
  readonly severidadeUpload = severidadeUpload;
  readonly formatarMoeda = formatarMoeda;
  readonly rotuloVariavel = rotuloVariavel;
  readonly JUSTIFICATIVA_MINIMA = JUSTIFICATIVA_MINIMA;
  readonly JUSTIFICATIVA_MAXIMA = JUSTIFICATIVA_MAXIMA;

  constructor() {
    if (!this.referencia) {
      this.carregando.set(false);
      this.mensagemErro.set('Competência inválida.');
      return;
    }
    this.carregar();
  }

  carregar(idUpload?: number): void {
    const referencia = this.referencia!;
    this.carregando.set(true);
    forkJoin({
      competencia: this.api.buscarCompetencia(referencia),
      uploads: this.api.listarUploads(referencia),
    })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: ({ competencia, uploads }) => {
          this.competencia.set(competencia);
          this.uploads.set(uploads);
          this.exibirUpload(idUpload ?? competencia.idUploadUtilizado);
        },
        error: (erro: unknown) => {
          this.carregando.set(false);
          this.mensagemErro.set(mensagemDaApi(erro, 'Não foi possível carregar a competência.'));
        },
      });
  }

  exibirUpload(idUpload: number | null): void {
    this.uploadExibido.set(idUpload);
    this.folhaAberta.set(null);
    const folhas$: Observable<FolhaPagamentoResponse[]> =
      idUpload === null ? of([]) : this.api.listarFolhas(this.referencia!, idUpload);
    this.carregando.set(true);
    folhas$
      .pipe(
        finalize(() => this.carregando.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (folhas) => this.folhas.set(folhas),
        error: (erro: unknown) =>
          this.mensagemErro.set(mensagemDaApi(erro, 'Não foi possível carregar as folhas.')),
      });
  }

  alternarFolha(matricula: string): void {
    this.folhaAberta.update((atual) => (atual === matricula ? null : matricula));
  }

  /** O backend aceita só CALCULADO desta competência; para FALHO a mensagem dele é exibida. */
  podeSelecionar(upload: UploadResponse): boolean {
    const status = this.status();
    return (
      this.gestorRh &&
      (status === 'ABERTA' || status === 'CALCULADA') &&
      upload.status !== 'CALCULANDO' &&
      upload.id !== this.competencia()?.idUploadUtilizado
    );
  }

  selecionarUpload(upload: UploadResponse): void {
    if (this.processando()) {
      return;
    }
    this.limparMensagens();
    this.processando.set(true);
    this.api
      .selecionarUpload(this.referencia!, upload.id)
      .pipe(
        finalize(() => this.processando.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (competencia) => {
          this.competencia.set(competencia);
          this.mensagemSucesso.set(`O upload #${upload.id} passou a valer para a competência.`);
          this.exibirUpload(upload.id);
        },
        error: (erro: unknown) =>
          this.mensagemErro.set(mensagemDaApi(erro, 'Não foi possível selecionar o upload.')),
      });
  }

  executar(acao: Exclude<Acao, 'REABRIR'>): void {
    this.alterarStatus(acao);
  }

  abrirReabertura(): void {
    this.justificativa.reset('');
    this.dialogoReabertura.set(true);
  }

  confirmarReabertura(): void {
    this.justificativa.markAsTouched();
    if (this.justificativa.invalid) {
      return;
    }
    this.alterarStatus('REABRIR', this.justificativa.value.trim());
  }

  private alterarStatus(acao: Acao, justificativa?: string): void {
    if (this.processando()) {
      return;
    }
    this.limparMensagens();
    this.processando.set(true);
    this.api
      .alterarStatus(this.referencia!, DESTINO[acao], justificativa)
      .pipe(
        finalize(() => this.processando.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (competencia) => {
          this.competencia.set(competencia);
          this.dialogoReabertura.set(false);
          this.mensagemSucesso.set(SUCESSO[acao]);
        },
        // 409 traz o motivo da transição recusada (ex.: upload em cálculo).
        error: (erro: unknown) => {
          const mensagem = mensagemDaApi(erro, 'Não foi possível alterar o status da competência.');
          if (acao === 'REABRIR') {
            this.dialogoReabertura.set(false);
          }
          this.mensagemErro.set(mensagem);
        },
      });
  }

  valores(folha: FolhaPagamentoResponse): { titulo: string; itens: ValorCalculadoResponse[] }[] {
    return [
      { titulo: 'Proventos', itens: folha.proventos },
      { titulo: 'Descontos', itens: folha.descontos },
      { titulo: 'Informativos', itens: folha.informativos },
      { titulo: 'Valores intermediários', itens: folha.valoresNaoRubrica },
    ].filter((grupo) => grupo.itens.length);
  }

  private limparMensagens(): void {
    this.mensagemErro.set('');
    this.mensagemSucesso.set('');
  }
}
