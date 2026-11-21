import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ButtonModule } from 'primeng/button';
import { MessageModule } from 'primeng/message';
import { Observable, catchError, finalize, map, of } from 'rxjs';

import { AuthService } from '../../core/services/auth.service';
import {
  ColaboradorInstitucional,
  OrganogramaApiService,
} from '../funcionarios/organograma/organograma-api.service';
import { FolhaApiService } from './folha-api.service';
import {
  FolhaPagamentoResponse,
  MinhaCompetenciaResponse,
  anoMes,
  mensagemDaApi,
  rotuloCompetencia,
} from './folha-api.models';
import { CabecalhoHolerite, HoleriteComponent } from './holerite';

const PREFIXO_USERNAME = 'colaborador-';

/**
 * Holerites do próprio usuário (HU016/HU017). As folhas vêm de /api/eu: o backend identifica o
 * colaborador pelo token e só devolve competências publicadas. O organograma completa o cabeçalho com
 * dados institucionais; se não for possível confirmar o registro, o cabeçalho fica só com o token.
 */
@Component({
  selector: 'app-meus-holerites',
  imports: [ButtonModule, MessageModule, HoleriteComponent],
  templateUrl: './meus-holerites.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MeusHoleritesComponent {
  private readonly api = inject(FolhaApiService);
  private readonly organograma = inject(OrganogramaApiService);
  private readonly auth = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);

  readonly competencias = signal<MinhaCompetenciaResponse[]>([]);
  readonly selecionada = signal<MinhaCompetenciaResponse | null>(null);
  readonly folhas = signal<FolhaPagamentoResponse[]>([]);
  readonly perfil = signal<ColaboradorInstitucional | null>(null);
  readonly carregando = signal(true);
  readonly mensagemErro = signal('');

  readonly rotuloCompetencia = rotuloCompetencia;
  readonly anoMes = anoMes;

  constructor() {
    this.carregarPerfil()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((perfil) => this.perfil.set(perfil));
    this.api
      .listarMinhasCompetencias()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (competencias) => {
          this.competencias.set(competencias);
          if (competencias.length) {
            this.abrir(competencias[0]);
          } else {
            this.carregando.set(false);
          }
        },
        error: (erro: unknown) => {
          this.carregando.set(false);
          this.mensagemErro.set(mensagemDaApi(erro, 'Não foi possível carregar seus holerites.'));
        },
      });
  }

  abrir(competencia: MinhaCompetenciaResponse): void {
    this.selecionada.set(competencia);
    this.carregando.set(true);
    this.mensagemErro.set('');
    this.api
      .buscarMinhasFolhas(competencia)
      .pipe(
        finalize(() => this.carregando.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (folhas) => this.folhas.set(folhas),
        error: (erro: unknown) => {
          this.folhas.set([]);
          this.mensagemErro.set(mensagemDaApi(erro, 'Não foi possível abrir o holerite.'));
        },
      });
  }

  imprimir(): void {
    window.print();
  }

  cabecalho(folha: FolhaPagamentoResponse): CabecalhoHolerite {
    const perfil = this.perfil();
    return {
      competencia: rotuloCompetencia(this.selecionada()!),
      nome: perfil?.nomeCompleto ?? this.auth.nomeAtual(),
      matricula: folha.matricula,
      cargo: perfil?.cargo,
      departamento: perfil?.departamento,
      estabelecimento: perfil?.estabelecimento,
      empresa: perfil?.empresa,
    };
  }

  private carregarPerfil(): Observable<ColaboradorInstitucional | null> {
    const username = this.auth.usernameAtual() ?? '';
    const id = Number(username.slice(PREFIXO_USERNAME.length));
    if (!username.startsWith(PREFIXO_USERNAME) || !Number.isSafeInteger(id) || id <= 0) {
      return of(null);
    }
    const nomeDoToken = this.auth.nomeAtual();
    return this.organograma.perfil(id).pipe(
      // Só usa o registro se o nome bater com o da conta logada.
      map((perfil) => (!nomeDoToken || perfil.nomeCompleto === nomeDoToken ? perfil : null)),
      catchError(() => of(null)),
    );
  }
}
