import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { InputNumberModule } from 'primeng/inputnumber';
import { MessageModule } from 'primeng/message';
import { SelectModule } from 'primeng/select';
import { TableModule } from 'primeng/table';
import { TagModule } from 'primeng/tag';
import { finalize } from 'rxjs';

import { AuthService } from '../../core/services/auth.service';
import { FolhaApiService } from './folha-api.service';
import {
  CompetenciaResponse,
  MESES,
  Mes,
  rotuloStatusCompetencia,
  anoMes,
  formatarMoeda,
  mensagemDaApi,
  rotuloCompetencia,
  rotuloMes,
  severidadeCompetencia,
} from './folha-api.models';

@Component({
  selector: 'app-competencias-folha',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    ButtonModule,
    DialogModule,
    InputNumberModule,
    MessageModule,
    SelectModule,
    TableModule,
    TagModule,
  ],
  templateUrl: './competencias-folha.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CompetenciasFolhaComponent {
  private readonly api = inject(FolhaApiService);
  private readonly destroyRef = inject(DestroyRef);

  /** Esconde a exclusão; o backend também a recusa a quem não é GESTOR_RH. */
  readonly podeExcluir = inject(AuthService).hasAnyRole('GESTOR_RH');

  readonly competencias = signal<CompetenciaResponse[]>([]);
  readonly carregando = signal(true);
  readonly salvando = signal(false);
  readonly dialogoCriacao = signal(false);
  readonly paraExcluir = signal<CompetenciaResponse | null>(null);
  readonly mensagemSucesso = signal('');
  readonly mensagemErro = signal('');
  readonly erroDialogo = signal('');

  readonly meses = MESES.map((mes) => ({ label: rotuloMes(mes), value: mes }));
  readonly form = inject(FormBuilder).nonNullable.group({
    ano: [
      new Date().getFullYear(),
      [Validators.required, Validators.min(2000), Validators.max(2999)],
    ],
    mes: [MESES[new Date().getMonth()] as Mes, Validators.required],
  });

  readonly rotuloCompetencia = rotuloCompetencia;
  readonly rotuloStatus = rotuloStatusCompetencia;
  readonly severidade = severidadeCompetencia;
  readonly formatarMoeda = formatarMoeda;
  readonly anoMes = anoMes;

  constructor() {
    this.carregar();
  }

  carregar(): void {
    this.carregando.set(true);
    this.api
      .listarCompetencias()
      .pipe(
        finalize(() => this.carregando.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (competencias) => this.competencias.set(competencias),
        error: (erro: unknown) =>
          this.mensagemErro.set(mensagemDaApi(erro, 'Não foi possível carregar as competências.')),
      });
  }

  abrirCriacao(): void {
    this.erroDialogo.set('');
    this.dialogoCriacao.set(true);
  }

  criar(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.salvando()) {
      return;
    }
    const { ano, mes } = this.form.getRawValue();
    this.salvando.set(true);
    this.erroDialogo.set('');
    this.api
      .criarCompetencia({ ano, mes })
      .pipe(
        finalize(() => this.salvando.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (criada) => {
          this.dialogoCriacao.set(false);
          this.mensagemErro.set('');
          this.mensagemSucesso.set(`Competência ${rotuloCompetencia(criada)} aberta.`);
          this.carregar();
        },
        // 409 traz o motivo do backend (competência já existe, fluxo desabilitado).
        error: (erro: unknown) =>
          this.erroDialogo.set(mensagemDaApi(erro, 'Não foi possível abrir a competência.')),
      });
  }

  confirmarExclusao(competencia: CompetenciaResponse): void {
    this.paraExcluir.set(competencia);
  }

  excluir(): void {
    const competencia = this.paraExcluir();
    if (!competencia || this.salvando()) {
      return;
    }
    this.salvando.set(true);
    this.api
      .excluirCompetencia(competencia)
      .pipe(
        finalize(() => this.salvando.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: () => {
          this.paraExcluir.set(null);
          this.mensagemErro.set('');
          this.mensagemSucesso.set(`Competência ${rotuloCompetencia(competencia)} excluída.`);
          this.carregar();
        },
        error: (erro: unknown) => {
          this.paraExcluir.set(null);
          this.mensagemSucesso.set('');
          this.mensagemErro.set(mensagemDaApi(erro, 'Não foi possível excluir a competência.'));
        },
      });
  }
}
