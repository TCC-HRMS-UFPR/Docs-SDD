import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  HostListener,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { MessageModule } from 'primeng/message';
import { ProgressBarModule } from 'primeng/progressbar';
import { ProgressSpinnerModule } from 'primeng/progressspinner';
import { SelectModule } from 'primeng/select';
import { TableModule } from 'primeng/table';
import { combineLatest, finalize } from 'rxjs';
import { CompetenciaFolha, EventoJornada, competenciaEditavel } from './folha-pagamento.models';
import { ModoFolhaComponent } from './modo-folha';
import { FolhaPagamentoService } from './folha-pagamento.service';
import { importarEventosJornada } from './jornada-importacao';

@Component({
  selector: 'app-jornada-competencia',
  standalone: true,
  imports: [
    ModoFolhaComponent,
    ButtonModule,
    FormsModule,
    InputTextModule,
    MessageModule,
    ProgressBarModule,
    ProgressSpinnerModule,
    SelectModule,
    TableModule,
  ],
  templateUrl: './jornada-competencia.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class JornadaCompetenciaComponent implements OnInit {
  readonly service = inject(FolhaPagamentoService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  readonly competencia = signal<CompetenciaFolha | null>(null);
  readonly eventosPersistidos = signal<EventoJornada[]>([]);
  readonly previa = signal<EventoJornada[]>([]);
  readonly carregando = signal(true);
  readonly processandoArquivo = signal(false);
  readonly salvando = signal(false);
  readonly progresso = signal(0);
  readonly nomeArquivo = signal('');
  readonly termoBusca = signal('');
  readonly departamento = signal<string | null>(null);
  readonly mensagemSucesso = signal('');
  readonly mensagemErro = signal('');
  readonly cargaLimpa = signal(false);
  private readonly formatadorNumero = new Intl.NumberFormat('pt-BR', {
    maximumFractionDigits: 2,
  });

  readonly somenteLeitura = computed(
    () => !this.competencia() || !competenciaEditavel(this.competencia()!.status),
  );
  readonly possuiPrevia = computed(() => this.previa().length > 0);
  readonly eventosBase = computed(() =>
    this.cargaLimpa() ? [] : this.possuiPrevia() ? this.previa() : this.eventosPersistidos(),
  );
  readonly exibirConferencia = computed(() => this.eventosBase().length > 0);
  readonly departamentos = computed(() =>
    [...new Set(this.eventosBase().map((evento) => evento.departamento))].sort(),
  );
  readonly eventosFiltrados = computed(() => {
    const termo = this.termoBusca().trim().toLocaleLowerCase('pt-BR');
    const termoNumerico = termo.replace(/\D/g, '');
    const departamento = this.departamento();
    return this.eventosBase().filter(
      (evento) =>
        (!termo ||
          evento.colaborador.toLocaleLowerCase('pt-BR').includes(termo) ||
          evento.matricula.toLocaleLowerCase('pt-BR').includes(termo) ||
          (!!termoNumerico && evento.cpf.replace(/\D/g, '').includes(termoNumerico))) &&
        (!departamento || evento.departamento === departamento),
    );
  });

  private competenciaId = 0;
  private leitura = 0;
  podeSair(): boolean {
    return !this.possuiPrevia() || window.confirm('Descartar a carga de jornada ainda não salva?');
  }
  @HostListener('window:beforeunload', ['$event']) antesDeSair(event: BeforeUnloadEvent): void {
    if (this.possuiPrevia()) {
      event.preventDefault();
      event.returnValue = '';
    }
  }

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

    combineLatest({
      competencia: this.service.buscarCompetencia(this.competenciaId),
      eventos: this.service.listarEventos(this.competenciaId),
    })
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.carregando.set(false)),
      )
      .subscribe({
        next: ({ competencia, eventos }) => {
          this.competencia.set(competencia);
          this.eventosPersistidos.set(eventos);
        },
        error: (error: unknown) => this.mensagemErro.set(this.mensagemDoErro(error)),
      });
  }

  aoBuscar(event: Event): void {
    this.termoBusca.set((event.target as HTMLInputElement).value);
  }

  aoSelecionarArquivo(event: Event): void {
    const input = event.target as HTMLInputElement;
    const arquivo = input.files?.[0];
    if (arquivo) {
      void this.processarArquivo(arquivo);
    }
    input.value = '';
  }

  permitirSoltar(event: DragEvent): void {
    event.preventDefault();
  }

  aoSoltar(event: DragEvent): void {
    event.preventDefault();
    const arquivo = event.dataTransfer?.files[0];
    if (arquivo) {
      void this.processarArquivo(arquivo);
    }
  }

  limparCarga(): void {
    this.leitura++;
    this.processandoArquivo.set(false);
    this.previa.set([]);
    this.cargaLimpa.set(true);
    this.nomeArquivo.set('');
    this.progresso.set(0);
    this.termoBusca.set('');
    this.departamento.set(null);
    this.limparMensagens();
  }

  salvarEValidar(): void {
    if (this.somenteLeitura() || this.processandoArquivo() || this.salvando()) return;
    const eventos = this.previa();
    if (!eventos.length) {
      this.mensagemErro.set('Importe um arquivo antes de salvar.');
      return;
    }

    this.salvando.set(true);
    this.limparMensagens();
    this.service
      .salvarEventos(this.competenciaId, eventos)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.salvando.set(false)),
      )
      .subscribe({
        next: (salvos) => {
          this.eventosPersistidos.set(salvos);
          this.previa.set([]);
          this.nomeArquivo.set('');
          this.progresso.set(0);
          this.mensagemSucesso.set('Jornada validada e salva para a competência.');
        },
        error: (error: unknown) => this.mensagemErro.set(this.mensagemDoErro(error)),
      });
  }

  voltar(): void {
    void this.router.navigate(['/funcionario-rh/folha']);
  }

  formatarNumero(valor: number): string {
    return this.formatadorNumero.format(valor);
  }

  rotuloCompetencia(): string {
    const competencia = this.competencia();
    if (!competencia) {
      return '';
    }
    return competencia.tipo === 'DECIMO_TERCEIRO'
      ? `13º/${competencia.ano}`
      : `${String(competencia.mes).padStart(2, '0')}/${competencia.ano}`;
  }

  private async processarArquivo(arquivo: File): Promise<void> {
    if (this.somenteLeitura()) {
      return;
    }
    if (!/\.(csv|txt)$/i.test(arquivo.name) || arquivo.size > 2 * 1024 * 1024) {
      this.mensagemErro.set('Selecione um arquivo .csv ou .txt de até 2 MiB.');
      return;
    }

    if (this.processandoArquivo() || this.salvando()) return;
    const leitura = ++this.leitura;
    this.limparMensagens();
    this.processandoArquivo.set(true);
    this.progresso.set(20);
    try {
      const conteudo = await arquivo.text();
      if (
        this.destroyRef.destroyed ||
        leitura !== this.leitura ||
        this.service.modo() !== 'DEMONSTRACAO'
      )
        return;
      this.progresso.set(55);
      const eventos = importarEventosJornada(conteudo);
      this.progresso.set(75);
      this.service
        .validarPrevia(this.competenciaId, eventos)
        .pipe(
          takeUntilDestroyed(this.destroyRef),
          finalize(() => this.processandoArquivo.set(false)),
        )
        .subscribe({
          next: (eventosValidados) => {
            this.previa.set(eventosValidados);
            this.cargaLimpa.set(false);
            this.nomeArquivo.set(arquivo.name);
            this.progresso.set(100);
            this.mensagemSucesso.set('Arquivo validado. Confira os eventos antes de salvar.');
          },
          error: (error: unknown) => {
            this.previa.set([]);
            this.progresso.set(0);
            this.mensagemErro.set(this.mensagemDoErro(error));
          },
        });
    } catch (error: unknown) {
      this.previa.set([]);
      this.progresso.set(0);
      this.processandoArquivo.set(false);
      this.mensagemErro.set(this.mensagemDoErro(error));
    }
  }

  private limparMensagens(): void {
    this.mensagemSucesso.set('');
    this.mensagemErro.set('');
  }

  private mensagemDoErro(error: unknown): string {
    return error instanceof Error ? error.message : 'Não foi possível processar a jornada.';
  }
}
