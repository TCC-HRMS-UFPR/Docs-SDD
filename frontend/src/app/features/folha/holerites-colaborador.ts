import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  inject,
  input,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ButtonModule } from 'primeng/button';
import { MessageModule } from 'primeng/message';
import { TagModule } from 'primeng/tag';
import { finalize } from 'rxjs';

import { FolhaApiService } from './folha-api.service';
import {
  CompetenciaResponse,
  FolhaPagamentoResponse,
  anoMes,
  mensagemDaApi,
  rotuloCompetencia,
  rotuloStatusCompetencia,
  severidadeCompetencia,
} from './folha-api.models';
import { CabecalhoHolerite, HoleriteComponent } from './holerite';

/**
 * Holerites de um colaborador na visão do RH (HU022/HU023): lê a folha da matrícula no upload em uso
 * de cada competência, inclusive antes da publicação, marcando o status.
 */
@Component({
  selector: 'app-holerites-colaborador',
  imports: [ButtonModule, MessageModule, TagModule, HoleriteComponent],
  templateUrl: './holerites-colaborador.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class HoleritesColaboradorComponent {
  private readonly api = inject(FolhaApiService);
  private readonly destroyRef = inject(DestroyRef);

  readonly matricula = input.required<string>();
  readonly nome = input<string | null>(null);
  readonly empresa = input<string | null>(null);
  readonly estabelecimento = input<string | null>(null);
  readonly cargo = input<string | null>(null);
  readonly departamento = input<string | null>(null);

  readonly competencias = signal<CompetenciaResponse[]>([]);
  readonly aberta = signal<CompetenciaResponse | null>(null);
  readonly folha = signal<FolhaPagamentoResponse | null>(null);
  readonly carregando = signal(false);
  readonly mensagem = signal('');

  /** Só competências com upload em uso têm folha para mostrar. */
  readonly comCalculo = computed(() =>
    this.competencias().filter((competencia) => competencia.idUploadUtilizado !== null),
  );

  readonly rotuloCompetencia = rotuloCompetencia;
  readonly rotuloStatus = rotuloStatusCompetencia;
  readonly severidade = severidadeCompetencia;
  readonly anoMes = anoMes;

  constructor() {
    this.api
      .listarCompetencias()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (competencias) => this.competencias.set(competencias),
        error: (erro: unknown) =>
          this.mensagem.set(mensagemDaApi(erro, 'Não foi possível carregar as competências.')),
      });
  }

  abrir(competencia: CompetenciaResponse): void {
    this.aberta.set(competencia);
    this.folha.set(null);
    this.mensagem.set('');
    this.carregando.set(true);
    this.api
      .buscarFolha(competencia, competencia.idUploadUtilizado!, this.matricula())
      .pipe(
        finalize(() => this.carregando.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (folha) => this.folha.set(folha),
        error: (erro: unknown) => {
          const resposta = erro as { status?: number };
          this.mensagem.set(
            resposta?.status === 404
              ? 'O contrato não tem folha no upload em uso desta competência.'
              : mensagemDaApi(erro, 'Não foi possível abrir o holerite.'),
          );
        },
      });
  }

  imprimir(): void {
    window.print();
  }

  aviso(competencia: CompetenciaResponse): string | null {
    return competencia.status === 'PUBLICADA'
      ? null
      : `Prévia: competência ${rotuloStatusCompetencia(competencia.status).toLowerCase()}, ainda não visível ao colaborador.`;
  }

  cabecalho(competencia: CompetenciaResponse): CabecalhoHolerite {
    return {
      competencia: rotuloCompetencia(competencia),
      nome: this.nome(),
      matricula: this.matricula(),
      cargo: this.cargo(),
      departamento: this.departamento(),
      empresa: this.empresa(),
      estabelecimento: this.estabelecimento(),
    };
  }
}
