import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { DialogModule } from 'primeng/dialog';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';
import { FluxoMotor } from './motor-folha.models';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { MessageModule } from 'primeng/message';
import { ProgressSpinnerModule } from 'primeng/progressspinner';
import { SelectModule } from 'primeng/select';
import { TableModule } from 'primeng/table';
import { TagModule } from 'primeng/tag';
import { finalize } from 'rxjs';
import {
  CompetenciaFolha,
  StatusCompetencia,
  TipoCompetencia,
  ROTULOS_STATUS,
  severidadeCompetencia,
} from './folha-pagamento.models';
import { ModoFolhaComponent } from './modo-folha';
import { FolhaPagamentoService } from './folha-pagamento.service';

@Component({
  selector: 'app-folha-pagamento',
  standalone: true,
  imports: [
    ModoFolhaComponent,
    ReactiveFormsModule,
    DialogModule,
    RouterLink,
    ButtonModule,
    FormsModule,
    MessageModule,
    ProgressSpinnerModule,
    SelectModule,
    TableModule,
    TagModule,
  ],
  templateUrl: './folha-pagamento.html',
  styleUrl: './folha-config.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FolhaPagamentoComponent implements OnInit {
  readonly gestorRh = inject(AuthService).hasAnyRole('GESTOR_RH');
  readonly service = inject(FolhaPagamentoService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  readonly fluxos = signal<FluxoMotor[]>([]);
  readonly fluxoSelecionado = signal('');
  readonly dialogo = signal(false);
  readonly form = inject(FormBuilder).nonNullable.group({
    ano: [2026, [Validators.required, Validators.min(1900), Validators.max(9999)]],
    mes: [10, [Validators.required, Validators.min(1), Validators.max(12)]],
    tipo: this.tipoControl(),
    fluxoNome: ['', Validators.required],
  });
  private tipoControl() {
    return inject(FormBuilder).nonNullable.control<TipoCompetencia>('ORDINARIA');
  }
  readonly anos = signal<number[]>([]);
  readonly anoSelecionado = signal<number | null>(null);
  readonly competencias = signal<CompetenciaFolha[]>([]);
  readonly carregando = signal(true);
  readonly calculandoId = signal<number | null>(null);
  readonly mensagemSucesso = signal('');
  readonly mensagemErro = signal('');
  private readonly formatadorMoeda = new Intl.NumberFormat('pt-BR', {
    style: 'currency',
    currency: 'BRL',
  });

  ngOnInit(): void {
    this.carregarAnos();
  }

  private carregarAnos(anoPreferido?: number): void {
    if (this.service.modo() === 'NAO_SELECIONADO') {
      this.carregando.set(false);
      return;
    }
    this.carregando.set(true);
    this.service.listarFluxos().subscribe({
      next: (f) => this.fluxos.set(f),
      error: (e: Error) => this.mensagemErro.set(e.message),
    });
    this.service
      .listarAnos()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (anos) => {
          this.anos.set(anos);
          const anoInicial = anoPreferido ?? anos[0] ?? new Date().getFullYear();
          this.anoSelecionado.set(anoInicial);
          this.carregarCompetencias(anoInicial);
        },
        error: (error: unknown) => {
          this.mensagemErro.set(this.mensagemDoErro(error));
          this.carregando.set(false);
        },
      });
  }

  alterarAno(ano: number): void {
    this.limparMensagens();
    this.anoSelecionado.set(ano);
    this.carregarCompetencias(ano);
  }

  alterarFluxo(nome: string): void {
    this.limparMensagens();
    this.fluxoSelecionado.set(nome);
    if (this.anoSelecionado() !== null) this.carregarCompetencias(this.anoSelecionado()!);
  }
  abrirDialogo(): void {
    this.form.reset({
      ano: this.anoSelecionado() ?? 2026,
      mes: 10,
      tipo: 'ORDINARIA',
      fluxoNome: this.fluxoSelecionado() || this.fluxos().find((f) => f.habilitado)?.nome || '',
    });
    this.dialogo.set(true);
    this.limparMensagens();
  }
  criar(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid) return;
    const { ano, mes, tipo, fluxoNome } = this.form.getRawValue();
    this.service.abrirCompetencia(ano, mes, tipo, fluxoNome).subscribe({
      next: () => {
        this.dialogo.set(false);
        this.carregarAnos(ano);
        this.mensagemSucesso.set('Competência aberta para o fluxo selecionado.');
      },
      error: (e: Error) => this.mensagemErro.set(e.message),
    });
  }
  gerenciarEntradas(competencia: CompetenciaFolha): void {
    void this.router.navigate(['/funcionario-rh/folha/competencias', competencia.id, 'entradas']);
  }
  gerenciarJornada(competencia: CompetenciaFolha): void {
    void this.router.navigate(['/funcionario-rh/folha/competencias', competencia.id, 'jornada']);
  }

  revisarCalculos(competencia: CompetenciaFolha): void {
    void this.router.navigate(['/funcionario-rh/folha/competencias', competencia.id, 'revisao']);
  }

  calcularFolha(competencia: CompetenciaFolha): void {
    if (this.service.motivoSimulacaoIndisponivel(competencia)) return;
    this.limparMensagens();
    this.calculandoId.set(competencia.id);
    this.service
      .recalcular(competencia.id)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.calculandoId.set(null)),
      )
      .subscribe({
        next: () => {
          this.mensagemSucesso.set(
            'Simulação demonstrativa concluída para a competência selecionada.',
          );
          const ano = this.anoSelecionado();
          if (ano !== null) {
            this.carregarCompetencias(ano, false);
          }
        },
        error: (error: unknown) => this.mensagemErro.set(this.mensagemDoErro(error)),
      });
  }

  rotuloCompetencia(competencia: CompetenciaFolha): string {
    if (competencia.tipo === 'DECIMO_TERCEIRO') {
      return `13º/${competencia.ano}`;
    }
    return `${String(competencia.mes).padStart(2, '0')}/${competencia.ano}`;
  }

  rotuloTipo(competencia: CompetenciaFolha): string {
    return competencia.tipo === 'ORDINARIA' ? 'Ordinária' : '13º Salário';
  }

  rotuloStatus(status: StatusCompetencia): string {
    return ROTULOS_STATUS[status];
  }

  severidadeStatus(status: StatusCompetencia): 'success' | 'warn' | 'info' {
    return severidadeCompetencia(status);
  }

  formatarMoeda(valor: number): string {
    return this.formatadorMoeda.format(valor);
  }

  private carregarCompetencias(ano: number, exibirCarregamento = true): void {
    if (exibirCarregamento) {
      this.carregando.set(true);
    }
    this.service
      .listarCompetencias(ano, this.fluxoSelecionado() || undefined)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.carregando.set(false)),
      )
      .subscribe({
        next: (competencias) => this.competencias.set(competencias),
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
