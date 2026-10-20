import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { MessageModule } from 'primeng/message';
import { ProgressSpinnerModule } from 'primeng/progressspinner';
import { SelectModule } from 'primeng/select';
import { TableModule } from 'primeng/table';
import { TagModule } from 'primeng/tag';
import { finalize } from 'rxjs';
import { CompetenciaFolha, StatusCompetencia } from './folha-pagamento.models';
import { ModoFolhaComponent } from './modo-folha';
import { FolhaPagamentoService } from './folha-pagamento.service';

@Component({
  selector: 'app-folha-pagamento',
  standalone: true,
  imports: [
    ModoFolhaComponent,
    ButtonModule,
    FormsModule,
    MessageModule,
    ProgressSpinnerModule,
    SelectModule,
    TableModule,
    TagModule,
  ],
  templateUrl: './folha-pagamento.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FolhaPagamentoComponent implements OnInit {
  readonly service = inject(FolhaPagamentoService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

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
    if (this.service.modo() === 'NAO_SELECIONADO') {
      this.carregando.set(false);
      return;
    }
    this.carregando.set(true);
    this.service
      .listarAnos()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (anos) => {
          this.anos.set(anos);
          const anoInicial = anos[0] ?? new Date().getFullYear();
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
    this.anoSelecionado.set(ano);
    this.carregarCompetencias(ano);
  }

  gerenciarJornada(competencia: CompetenciaFolha): void {
    void this.router.navigate(['/funcionario-rh/folha/competencias', competencia.id, 'jornada']);
  }

  revisarCalculos(competencia: CompetenciaFolha): void {
    void this.router.navigate(['/funcionario-rh/folha/competencias', competencia.id, 'revisao']);
  }

  calcularFolha(competencia: CompetenciaFolha): void {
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
          this.mensagemSucesso.set('Cálculo da folha concluído para a competência selecionada.');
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
    return {
      EM_ABERTO: 'Em aberto',
      FECHADA: 'Fechada',
      PUBLICADA: 'Publicada',
    }[status];
  }

  severidadeStatus(status: StatusCompetencia): 'success' | 'warn' | 'info' {
    return { EM_ABERTO: 'warn', FECHADA: 'info', PUBLICADA: 'success' }[status] as
      'success' | 'warn' | 'info';
  }

  formatarMoeda(valor: number): string {
    return this.formatadorMoeda.format(valor);
  }

  private carregarCompetencias(ano: number, exibirCarregamento = true): void {
    this.limparMensagens();
    if (exibirCarregamento) {
      this.carregando.set(true);
    }
    this.service
      .listarCompetencias(ano)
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
