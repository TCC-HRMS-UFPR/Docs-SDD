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
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { MessageModule } from 'primeng/message';
import { combineLatest, finalize } from 'rxjs';
import { ConfirmacaoExclusaoComponent } from '../../gestor-rh/departamentos/components/confirmacao-exclusao/confirmacao-exclusao';
import { EstabelecimentoFormComponent } from './components/estabelecimento-form/estabelecimento-form';
import { EstabelecimentoTabelaComponent } from './components/estabelecimento-tabela/estabelecimento-tabela';
import {
  EmpresaOpcao,
  Estabelecimento,
  EstabelecimentoFormValue,
  EstabelecimentoLinha,
} from './estabelecimentos.models';
import { EstabelecimentoService } from './estabelecimentos.service';

@Component({
  selector: 'app-estabelecimentos',
  standalone: true,
  imports: [
    ButtonModule,
    InputTextModule,
    MessageModule,
    ConfirmacaoExclusaoComponent,
    EstabelecimentoFormComponent,
    EstabelecimentoTabelaComponent,
  ],
  templateUrl: './estabelecimentos.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EstabelecimentosComponent implements OnInit {
  private readonly service = inject(EstabelecimentoService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly registros = signal<Estabelecimento[]>([]);

  readonly empresas = signal<EmpresaOpcao[]>([]);
  readonly carregando = signal(true);
  readonly termoBusca = signal('');
  readonly formAberto = signal(false);
  readonly estabelecimentoEditando = signal<Estabelecimento | null>(null);
  readonly salvando = signal(false);
  readonly excluindoAlvo = signal<EstabelecimentoLinha | null>(null);
  readonly excluindo = signal(false);
  readonly mensagemSucesso = signal('');
  readonly mensagemErro = signal('');

  readonly linhas = computed<EstabelecimentoLinha[]>(() => {
    const termo = this.termoBusca().trim().toLowerCase();
    const termoNumerico = termo.replace(/\D/g, '');

    return this.registros()
      .filter(
        (registro) =>
          !termo ||
          registro.nomeEstabelecimento.toLowerCase().includes(termo) ||
          (termoNumerico && registro.cnpj.includes(termoNumerico)),
      )
      .map((registro) => ({
        ...registro,
        nomeEmpresa:
          this.empresas().find((empresa) => empresa.id === registro.empresaId)?.razaoSocial ?? '-',
      }));
  });

  ngOnInit(): void {
    combineLatest({
      registros: this.service.listarTodos(),
      empresas: this.service.listarEmpresas(),
    })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: ({ registros, empresas }) => {
          this.registros.set(registros);
          this.empresas.set(empresas);
          this.carregando.set(false);
        },
        error: (error: unknown) => {
          this.mensagemErro.set(this.mensagemDoErro(error));
          this.carregando.set(false);
        },
      });
  }

  aoBuscar(event: Event): void {
    this.termoBusca.set((event.target as HTMLInputElement).value);
  }

  abrirCriacao(): void {
    this.limparMensagens();
    this.estabelecimentoEditando.set(null);
    this.formAberto.set(true);
  }

  abrirEdicao(linha: EstabelecimentoLinha): void {
    const estabelecimento = this.registros().find((registro) => registro.id === linha.id) ?? null;
    this.limparMensagens();
    this.estabelecimentoEditando.set(estabelecimento);
    this.formAberto.set(true);
  }

  aoSalvar(value: EstabelecimentoFormValue): void {
    const editando = this.estabelecimentoEditando();
    const operacao = editando
      ? this.service.atualizar(editando.id, value)
      : this.service.criar(value);

    this.salvando.set(true);
    this.mensagemErro.set('');
    operacao.pipe(finalize(() => this.salvando.set(false))).subscribe({
      next: () => {
        this.mensagemSucesso.set(
          editando
            ? 'Estabelecimento atualizado com sucesso.'
            : 'Estabelecimento cadastrado com sucesso.',
        );
        this.formAberto.set(false);
        this.estabelecimentoEditando.set(null);
      },
      error: (error: unknown) => this.mensagemErro.set(this.mensagemDoErro(error)),
    });
  }

  solicitarExclusao(linha: EstabelecimentoLinha): void {
    this.limparMensagens();
    this.excluindoAlvo.set(linha);
  }

  confirmarExclusao(): void {
    const alvo = this.excluindoAlvo();
    if (!alvo) {
      return;
    }

    this.excluindo.set(true);
    this.service
      .excluirLocal(alvo.id)
      .pipe(finalize(() => this.excluindo.set(false)))
      .subscribe({
        next: () => {
          this.mensagemSucesso.set('Estabelecimento excluído com sucesso.');
          this.excluindoAlvo.set(null);
        },
        error: (error: unknown) => {
          this.mensagemErro.set(this.mensagemDoErro(error));
          this.excluindoAlvo.set(null);
        },
      });
  }

  textoConfirmacaoExclusao(): string {
    const alvo = this.excluindoAlvo();
    return alvo ? `Tem certeza que deseja excluir "${alvo.nomeEstabelecimento}"?` : '';
  }

  private limparMensagens(): void {
    this.mensagemSucesso.set('');
    this.mensagemErro.set('');
  }

  private mensagemDoErro(error: unknown): string {
    return error instanceof Error ? error.message : 'Não foi possível concluir a operação.';
  }
}
