import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  signal,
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
  ResumoCalculoFolha,
} from './folha-pagamento.models';
import { FolhaPagamentoService } from './folha-pagamento.service';

@Component({
  selector: 'app-revisao-folha',
  standalone: true,
  imports: [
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
  private readonly service = inject(FolhaPagamentoService);
  private readonly auth = inject(AuthService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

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
    this.competenciaId = Number(this.route.snapshot.paramMap.get('competenciaId'));
    if (!Number.isInteger(this.competenciaId) || this.competenciaId <= 0) {
      this.mensagemErro.set('Competência inválida.');
      this.carregando.set(false);
      return;
    }
    this.carregarResumo();
  }

  recalcular(): void {
    this.executarProcessamento(
      this.service.recalcular(this.competenciaId),
      'Folha recalculada com sucesso.',
    );
  }

  fechar(): void {
    this.confirmarFechamento.set(false);
    this.executarProcessamento(
      this.service.fechar(this.competenciaId),
      'Competência fechada e disponibilizada para publicação dos holerites.',
      true,
    );
  }

  abrirReabertura(): void {
    this.justificativa.set('');
    this.limparMensagens();
    this.dialogoReabertura.set(true);
  }

  reabrir(): void {
    if (!this.justificativaValida()) {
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
    return { EM_ABERTO: 'Em aberto', FECHADA: 'Fechada', PUBLICADA: 'Publicada' }[status];
  }

  severidadeCompetencia(status: StatusCompetencia): 'success' | 'warn' | 'info' {
    return { EM_ABERTO: 'warn', FECHADA: 'info', PUBLICADA: 'success' }[status] as
      'success' | 'warn' | 'info';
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
