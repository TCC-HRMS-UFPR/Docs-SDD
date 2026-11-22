import { normalizarCnpj } from '../../../core/forms/cnpj';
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
import { finalize, forkJoin } from 'rxjs';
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
  readonly mensagemSucesso = signal('');
  readonly mensagemErro = signal('');

  readonly linhas = computed<EstabelecimentoLinha[]>(() => {
    const termo = this.termoBusca().trim().toLowerCase();
    const termoCnpj = normalizarCnpj(termo);

    return this.registros()
      .filter(
        (registro) =>
          !termo ||
          registro.nomeEstabelecimento.toLowerCase().includes(termo) ||
          (termoCnpj.length > 1 && registro.cnpj.includes(termoCnpj)),
      )
      .map((registro) => ({
        ...registro,
        nomeEmpresa:
          this.empresas().find((empresa) => empresa.id === registro.empresaId)?.razaoSocial ?? '-',
      }));
  });

  ngOnInit(): void {
    this.carregar();
  }

  private carregar(): void {
    this.carregando.set(true);
    forkJoin({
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
        this.carregar();
      },
      error: (error: unknown) => this.mensagemErro.set(this.mensagemDoErro(error)),
    });
  }

  private limparMensagens(): void {
    this.mensagemSucesso.set('');
    this.mensagemErro.set('');
  }

  private mensagemDoErro(error: unknown): string {
    const detail = (error as { error?: { detail?: unknown } } | null)?.error?.detail;
    if (typeof detail === 'string' && detail.trim()) {
      return detail;
    }
    return error instanceof Error ? error.message : 'Não foi possível concluir a operação.';
  }
}
