import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  inject,
  input,
  OnInit,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { MessageModule } from 'primeng/message';
import { combineLatest, finalize } from 'rxjs';
import { EstabelecimentoService } from '../../../../rh-admin/estabelecimentos/estabelecimentos.service';
import {
  ConfiguracaoDepartamentoCrud,
  Departamento,
  DepartamentoFormValue,
  DepartamentoLinha,
  DepartamentoPaiOpcao,
  EstabelecimentoOpcao,
  GestorOpcao,
  montarDepartamentoLinha,
} from '../../departamentos.models';
import { DepartamentoService } from '../../departamentos.service';
import { ConfirmacaoExclusaoComponent } from '../confirmacao-exclusao/confirmacao-exclusao';
import { DepartamentoFormComponent } from '../departamento-form/departamento-form';
import { DepartamentoTabelaComponent } from '../departamento-tabela/departamento-tabela';

@Component({
  selector: 'app-departamento-crud',
  standalone: true,
  imports: [
    ButtonModule,
    InputTextModule,
    MessageModule,
    ConfirmacaoExclusaoComponent,
    DepartamentoFormComponent,
    DepartamentoTabelaComponent,
  ],
  templateUrl: './departamento-crud.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DepartamentoCrudComponent implements OnInit {
  readonly config = input.required<ConfiguracaoDepartamentoCrud>();

  private readonly departamentoService = inject(DepartamentoService);
  private readonly estabelecimentoService = inject(EstabelecimentoService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly registros = signal<Departamento[]>([]);

  readonly estabelecimentos = signal<EstabelecimentoOpcao[]>([]);
  readonly gestores = signal<GestorOpcao[]>([]);
  readonly opcoesPai = signal<DepartamentoPaiOpcao[]>([]);
  readonly carregando = signal(true);
  readonly termoBusca = signal('');
  readonly formAberto = signal(false);
  readonly departamentoEditando = signal<Departamento | null>(null);
  readonly salvando = signal(false);
  readonly excluindoAlvo = signal<DepartamentoLinha | null>(null);
  readonly excluindo = signal(false);
  readonly mensagemSucesso = signal('');
  readonly mensagemErro = signal('');

  readonly linhas = computed<DepartamentoLinha[]>(() => {
    const termo = this.termoBusca().trim().toLowerCase();
    const filtrados = termo
      ? this.registros().filter(
          (departamento) =>
            departamento.nomeDepartamento.toLowerCase().includes(termo) ||
            departamento.centroCusto.toLowerCase().includes(termo),
        )
      : this.registros();

    return filtrados.map((departamento) =>
      montarDepartamentoLinha(
        departamento,
        this.estabelecimentos(),
        this.gestores(),
        this.opcoesPai(),
      ),
    );
  });

  ngOnInit(): void {
    combineLatest({
      registros: this.departamentoService.listarPorTipo(this.config().tipo),
      gestores: this.departamentoService.listarGestores(),
      opcoesPai: this.departamentoService.listarOpcoesPai(this.config().tipo),
      estabelecimentos: this.estabelecimentoService.listarTodos(),
    })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: ({ registros, gestores, opcoesPai, estabelecimentos }) => {
          this.registros.set(registros);
          this.gestores.set(gestores);
          this.opcoesPai.set(opcoesPai);
          this.estabelecimentos.set(
            estabelecimentos.map((estabelecimento) => ({
              id: estabelecimento.id,
              nome: estabelecimento.nomeEstabelecimento,
            })),
          );
          this.carregando.set(false);
        },
        error: (error: unknown) => {
          this.mensagemErro.set(this.mensagemDoErro(error));
          this.carregando.set(false);
        },
      });
  }

  aoBuscar(evento: Event): void {
    this.termoBusca.set((evento.target as HTMLInputElement).value);
  }

  abrirCriacao(): void {
    this.limparMensagens();
    this.departamentoEditando.set(null);
    this.formAberto.set(true);
  }

  abrirEdicao(linha: DepartamentoLinha): void {
    const departamento = this.registros().find((item) => item.id === linha.id) ?? null;
    this.limparMensagens();
    this.departamentoEditando.set(departamento);
    this.formAberto.set(true);
  }

  aoSalvar(value: DepartamentoFormValue): void {
    const editando = this.departamentoEditando();
    const config = this.config();
    const operacao = editando
      ? this.departamentoService.atualizar(editando.id, config.tipo, value)
      : this.departamentoService.criar(config.tipo, value);

    this.salvando.set(true);
    this.mensagemErro.set('');
    operacao.pipe(finalize(() => this.salvando.set(false))).subscribe({
      next: () => {
        this.mensagemSucesso.set(
          editando
            ? `${config.rotuloEntidade} atualizada com sucesso.`
            : `${config.rotuloEntidade} cadastrada com sucesso.`,
        );
        this.formAberto.set(false);
        this.departamentoEditando.set(null);
      },
      error: (error: unknown) => this.mensagemErro.set(this.mensagemDoErro(error)),
    });
  }

  solicitarExclusao(linha: DepartamentoLinha): void {
    this.limparMensagens();
    this.excluindoAlvo.set(linha);
  }

  confirmarExclusao(): void {
    const alvo = this.excluindoAlvo();
    if (!alvo) {
      return;
    }

    this.excluindo.set(true);
    this.departamentoService
      .excluirLocal(alvo.id)
      .pipe(finalize(() => this.excluindo.set(false)))
      .subscribe({
        next: () => {
          this.mensagemSucesso.set(`${this.config().rotuloEntidade} excluída com sucesso.`);
          this.excluindoAlvo.set(null);
        },
        error: (error: unknown) => {
          this.mensagemErro.set(this.mensagemDoErro(error));
          this.excluindoAlvo.set(null);
        },
      });
  }

  cancelarExclusao(): void {
    this.excluindoAlvo.set(null);
  }

  textoConfirmacaoExclusao(): string {
    const alvo = this.excluindoAlvo();
    return alvo ? `Tem certeza que deseja excluir "${alvo.nomeDepartamento}"?` : '';
  }

  private limparMensagens(): void {
    this.mensagemSucesso.set('');
    this.mensagemErro.set('');
  }

  private mensagemDoErro(error: unknown): string {
    return error instanceof Error ? error.message : 'Não foi possível concluir a operação.';
  }
}
