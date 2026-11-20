import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  Injector,
  OnInit,
  computed,
  afterNextRender,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { MessageModule } from 'primeng/message';
import { ProgressSpinnerModule } from 'primeng/progressspinner';
import { TableModule } from 'primeng/table';
import { TagModule } from 'primeng/tag';
import { TextareaModule } from 'primeng/textarea';
import { Observable, finalize } from 'rxjs';
import { AuthService } from '../../../core/services/auth.service';
import {
  CompetenciaFolha,
  StatusCalculo,
  StatusCompetencia,
  ROTULOS_STATUS,
  formatarDataHora,
  severidadeCompetencia,
  ResumoCalculoFolha,
} from './folha-pagamento.models';
import { MemoriaFolhaComponent } from './memoria-folha';
import { EventoHistoricoFolha } from './motor-folha.models';
import { CalculoContratoFolha } from './folha-pagamento.models';
import { FluxoFolhaComponent } from './fluxo-folha';
import { ModoFolhaComponent } from './modo-folha';
import { FolhaPagamentoService } from './folha-pagamento.service';

@Component({
  selector: 'app-revisao-folha',
  standalone: true,
  imports: [
    ModoFolhaComponent,
    MemoriaFolhaComponent,
    FluxoFolhaComponent,
    ButtonModule,
    DialogModule,
    FormsModule,
    MessageModule,
    ProgressSpinnerModule,
    TableModule,
    TagModule,
    TextareaModule,
  ],
  templateUrl: './revisao-folha.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class RevisaoFolhaComponent implements OnInit {
  readonly service = inject(FolhaPagamentoService);
  private readonly auth = inject(AuthService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private readonly elemento = inject<ElementRef<HTMLElement>>(ElementRef);
  private readonly injector = inject(Injector);

  readonly fluxo = viewChild(FluxoFolhaComponent);
  readonly contratoSelecionado = signal<string | null>(null);
  readonly contratoFluxo = computed(
    () => this.resumo()?.contratos.find((c) => c.matricula === this.contratoSelecionado()) ?? null,
  );

  podeSair(): boolean {
    return this.fluxo()?.podeSair() ?? true;
  }
  private origemFluxo: HTMLElement | null = null;

  fecharFluxo(): void {
    this.contratoSelecionado.set(null);
    this.origemFluxo?.focus();
  }

  selecionarContrato(matricula: string, event: Event): void {
    this.origemFluxo = event.currentTarget as HTMLElement;
    this.contratoSelecionado.set(matricula);
    afterNextRender(
      () => {
        const titulo = this.elemento.nativeElement.querySelector<HTMLElement>('#fluxo-titulo');
        titulo?.focus({ preventScroll: true });
        titulo?.scrollIntoView({ block: 'start' });
      },
      { injector: this.injector },
    );
  }

  readonly memoria = signal<CalculoContratoFolha | null>(null);
  readonly historico = signal<EventoHistoricoFolha[]>([]);
  readonly formatarDataHora = formatarDataHora;
  readonly resumo = signal<ResumoCalculoFolha | null>(null);
  readonly carregando = signal(true);
  readonly processando = signal(false);
  readonly confirmarFechamento = signal(false);
  readonly dialogoReabertura = signal(false);
  readonly justificativa = signal('');
  readonly mensagemSucesso = signal('');
  readonly mensagemErro = signal('');
  readonly gestorRh = this.auth.hasAnyRole('GESTOR_RH');
  private readonly formatadorMoeda = new Intl.NumberFormat('pt-BR', {
    style: 'currency',
    currency: 'BRL',
  });

  readonly possuiErros = computed(
    () =>
      this.resumo()?.contratos.some((contrato) => contrato.status === 'ERRO_CONSISTENCIA') ?? false,
  );
  readonly justificativaValida = computed(() => this.justificativa().trim().length >= 20);

  private competenciaId = 0;

  ngOnInit(): void {
    if (this.service.modo() === 'NAO_SELECIONADO') {
      this.carregando.set(false);
      return;
    }
    this.carregando.set(true);
    this.competenciaId = Number(this.route.snapshot.paramMap.get('competenciaId'));
    if (!Number.isInteger(this.competenciaId) || this.competenciaId <= 0) {
      this.mensagemErro.set('Competência inválida.');
      this.carregando.set(false);
      return;
    }
    this.carregarResumo();
    this.carregarHistorico();
  }

  recalcular(): void {
    if (!this.resumo() || this.service.motivoSimulacaoIndisponivel(this.resumo()!.competencia))
      return;
    if (!this.podeSair()) return;
    this.executarProcessamento(
      this.service.recalcular(this.competenciaId),
      'Simulação demonstrativa concluída.',
    );
  }

  fechar(): void {
    if (!this.gestorRh || this.resumo()?.competencia.status !== 'CALCULADA') return;
    if (!this.podeSair()) return;
    this.confirmarFechamento.set(false);
    this.executarProcessamento(
      this.service.fechar(this.competenciaId),
      'Competência fechada.',
      true,
    );
  }

  abrirReabertura(): void {
    if (
      !this.gestorRh ||
      !['FECHADA', 'PUBLICADA'].includes(this.resumo()?.competencia.status ?? '')
    )
      return;
    this.justificativa.set('');
    this.limparMensagens();
    this.dialogoReabertura.set(true);
  }

  reabrir(): void {
    if (
      !this.gestorRh ||
      !['FECHADA', 'PUBLICADA'].includes(this.resumo()?.competencia.status ?? '') ||
      !this.justificativaValida()
    ) {
      return;
    }
    this.dialogoReabertura.set(false);
    this.executarProcessamento(
      this.service.reabrir(this.competenciaId, { justificativa: this.justificativa() }),
      'Competência reaberta. A justificativa foi registrada.',
      true,
    );
  }

  voltar(): void {
    void this.router.navigate(['/funcionario-rh/folha']);
  }

  formatarMoeda(valor: number): string {
    return this.formatadorMoeda.format(valor);
  }

  rotuloCompetencia(): string {
    const competencia = this.resumo()?.competencia;
    if (!competencia) {
      return '';
    }
    return competencia.tipo === 'DECIMO_TERCEIRO'
      ? `13º/${competencia.ano}`
      : `${String(competencia.mes).padStart(2, '0')}/${competencia.ano}`;
  }

  rotuloStatusCompetencia(status: StatusCompetencia): string {
    return ROTULOS_STATUS[status];
  }

  severidadeCompetencia(status: StatusCompetencia): 'success' | 'warn' | 'info' {
    return severidadeCompetencia(status);
  }

  rotuloStatusCalculo(status: StatusCalculo): string {
    return {
      SUCESSO: 'Sucesso',
      ALERTA_VARIACAO: 'Alerta: variação excessiva',
      ERRO_CONSISTENCIA: 'Erro de consistência',
    }[status];
  }

  severidadeCalculo(status: StatusCalculo): 'success' | 'warn' | 'danger' {
    return { SUCESSO: 'success', ALERTA_VARIACAO: 'warn', ERRO_CONSISTENCIA: 'danger' }[status] as
      'success' | 'warn' | 'danger';
  }

  private carregarHistorico(): void {
    this.service
      .listarHistorico(this.competenciaId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (h) => this.historico.set(h),
        error: (e: Error) => this.mensagemErro.set(e.message),
      });
  }
  private carregarResumo(exibirCarregamento = true): void {
    if (exibirCarregamento) {
      this.carregando.set(true);
    }
    this.service
      .buscarResumoCalculo(this.competenciaId)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.carregando.set(false)),
      )
      .subscribe({
        next: (resumo) => this.resumo.set(resumo),
        error: (error: unknown) => this.mensagemErro.set(this.mensagemDoErro(error)),
      });
  }

  private executarProcessamento(
    operacao: Observable<ResumoCalculoFolha | CompetenciaFolha>,
    mensagem: string,
    recarregar = false,
  ): void {
    this.limparMensagens();
    this.processando.set(true);
    operacao
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.processando.set(false)),
      )
      .subscribe({
        next: (resultado) => {
          if ('contratos' in resultado) {
            this.resumo.set(resultado);
          } else if (recarregar) {
            this.carregarResumo(false);
          }
          this.mensagemSucesso.set(mensagem);
          this.carregarHistorico();
        },
        error: (error: unknown) => this.mensagemErro.set(this.mensagemDoErro(error)),
      });
  }

  private limparMensagens(): void {
    this.mensagemSucesso.set('');
    this.mensagemErro.set('');
  }

  private mensagemDoErro(error: unknown): string {
    return error instanceof Error ? error.message : 'Não foi possível concluir a operação.';
  }
}
