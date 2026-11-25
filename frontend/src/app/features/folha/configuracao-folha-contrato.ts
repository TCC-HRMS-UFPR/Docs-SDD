import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  effect,
  inject,
  input,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { ButtonModule } from 'primeng/button';
import { InputNumberModule } from 'primeng/inputnumber';
import { MessageModule } from 'primeng/message';
import { SelectModule } from 'primeng/select';
import { Observable, finalize, forkJoin } from 'rxjs';

import { FolhaApiService } from './folha-api.service';
import { VariavelResponse, mensagemDaApi } from './folha-api.models';
import {
  ConfiguracaoFolhaContratoResponse,
  ConfiguracaoFolhaContratoService,
} from './configuracao-folha-contrato.service';
import { dependentes } from './motor/referencias-variaveis';
import { rotuloVariavel } from './rotulo-variavel';

/** REMUNERACAO vem do próprio contrato; não é configurável aqui. */
const REMUNERACAO = 'REMUNERACAO';

/**
 * Seção "Configuração da folha" da edição do colaborador (RF024).
 * Uma variável CONTRATUAL sem valor faz o motor pular o cálculo dela e de tudo o que depende dela,
 * por isso as que faltam aparecem destacadas, com o preenchimento a um clique.
 */
@Component({
  selector: 'app-configuracao-folha-contrato',
  imports: [FormsModule, ButtonModule, InputNumberModule, MessageModule, SelectModule],
  templateUrl: './configuracao-folha-contrato.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ConfiguracaoFolhaContratoComponent {
  private readonly api = inject(ConfiguracaoFolhaContratoService);
  private readonly folhaApi = inject(FolhaApiService);
  private readonly destroyRef = inject(DestroyRef);

  readonly colaboradorId = input.required<number>();

  readonly configuracao = signal<ConfiguracaoFolhaContratoResponse | null>(null);
  readonly variaveis = signal<VariavelResponse[]>([]);
  readonly carregando = signal(true);
  readonly salvando = signal(false);
  readonly mensagemErro = signal('');
  readonly mensagemSucesso = signal('');
  readonly remocaoPendente = signal<{ idEntrada: number; nome: string; afetados: string[] } | null>(
    null,
  );
  /** Valores digitados, por id de variável (novos) ou de entrada (existentes). */
  readonly rascunho: Record<string, number | null> = {};
  calculoSelecionado: number | null = null;
  beneficioSelecionado: number | null = null;
  valorBeneficio: number | null = null;

  readonly entradas = computed(() =>
    [...(this.configuracao()?.entradasContratuais ?? [])].sort((a, b) =>
      a.nomeVariavel.localeCompare(b.nomeVariavel),
    ),
  );
  private readonly contratuaisSemValor = computed(() => {
    const preenchidas = new Set(this.entradas().map((entrada) => entrada.idVariavel));
    return this.variaveis().filter(
      (v) => v.tipo === 'CONTRATUAL' && v.nome !== REMUNERACAO && !preenchidas.has(v.id),
    );
  });
  /** Parâmetros do cálculo: sem valor, o motor pula o que depende deles. */
  readonly semValor = computed(() => this.contratuaisSemValor().filter((v) => !v.tipoRubrica));
  /** Valores com rubrica (benefícios) são opcionais: só entram para quem tem direito. */
  readonly beneficiosDisponiveis = computed(() =>
    this.contratuaisSemValor()
      .filter((v) => v.tipoRubrica)
      .map((v) => ({ label: rotuloVariavel(v.nome), value: v.id })),
  );
  readonly calculosDisponiveis = computed(() => {
    const associados = new Set(
      (this.configuracao()?.associacoesCalculo ?? []).map((associacao) => associacao.idCalculo),
    );
    return this.variaveis()
      .filter((v) => v.tipo === 'CALCULO_CONTRATUAL' && !associados.has(v.id))
      .map((v) => ({ label: rotuloVariavel(v.nome), value: v.id }));
  });

  readonly rotuloVariavel = rotuloVariavel;

  constructor() {
    effect(() => this.carregar(this.colaboradorId()));
  }

  carregar(colaboradorId: number): void {
    this.carregando.set(true);
    forkJoin({
      configuracao: this.api.buscar(colaboradorId),
      variaveis: this.folhaApi.listarVariaveis(),
    })
      .pipe(
        finalize(() => this.carregando.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: ({ configuracao, variaveis }) => {
          this.configuracao.set(configuracao);
          this.variaveis.set(variaveis);
        },
        error: (erro: unknown) =>
          this.mensagemErro.set(
            mensagemDaApi(erro, 'Não foi possível carregar a configuração da folha do contrato.'),
          ),
      });
  }

  adicionar(variavel: VariavelResponse, valor: number | null | undefined): void {
    if (valor === null || valor === undefined || valor < 0) {
      this.mensagemErro.set(
        `Informe um valor maior ou igual a zero para ${rotuloVariavel(variavel.nome)}.`,
      );
      return;
    }
    this.executar(
      this.api.adicionarEntrada(this.colaboradorId(), variavel.id, valor),
      `${rotuloVariavel(variavel.nome)} incluído no contrato.`,
    );
  }

  adicionarBeneficio(): void {
    const variavel = this.variaveis().find((v) => v.id === this.beneficioSelecionado);
    if (!variavel) {
      return;
    }
    const valor = this.valorBeneficio;
    this.adicionar(variavel, valor);
    if (valor !== null && valor >= 0) {
      this.beneficioSelecionado = null;
      this.valorBeneficio = null;
    }
  }

  alterar(idEntrada: number, nome: string, valor: number | null | undefined): void {
    if (valor === null || valor === undefined || valor < 0) {
      this.mensagemErro.set(`Informe um valor maior ou igual a zero para ${rotuloVariavel(nome)}.`);
      return;
    }
    this.executar(
      this.api.alterarEntrada(this.colaboradorId(), idEntrada, valor),
      `${rotuloVariavel(nome)} atualizado. Folhas já calculadas mantêm o valor anterior.`,
    );
  }

  /** Sem o valor, o motor pula quem depende dele: pede confirmação antes. */
  remover(idEntrada: number, nome: string): void {
    const afetados = dependentes(this.variaveis(), nome);
    if (afetados.length) {
      this.mensagemSucesso.set('');
      this.remocaoPendente.set({ idEntrada, nome, afetados: afetados.map(rotuloVariavel) });
      return;
    }
    this.confirmarRemocao(idEntrada, nome);
  }

  confirmarRemocao(idEntrada: number, nome: string): void {
    this.remocaoPendente.set(null);
    this.executar(
      this.api.removerEntrada(this.colaboradorId(), idEntrada),
      `${rotuloVariavel(nome)} removido do contrato.`,
    );
  }

  associar(): void {
    if (this.calculoSelecionado === null) {
      return;
    }
    this.executar(
      this.api.associarCalculo(this.colaboradorId(), this.calculoSelecionado),
      'Cálculo associado ao contrato.',
    );
    this.calculoSelecionado = null;
  }

  removerAssociacao(idAssociacao: number, nome: string): void {
    this.executar(
      this.api.removerAssociacao(this.colaboradorId(), idAssociacao),
      `${rotuloVariavel(nome)} deixa de ser calculado para este contrato.`,
    );
  }

  private executar(operacao: Observable<unknown>, sucesso: string): void {
    if (this.salvando()) {
      return;
    }
    this.salvando.set(true);
    this.mensagemErro.set('');
    this.mensagemSucesso.set('');
    operacao
      .pipe(
        finalize(() => this.salvando.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: () => {
          this.mensagemSucesso.set(sucesso);
          this.carregar(this.colaboradorId());
        },
        error: (erro: unknown) =>
          this.mensagemErro.set(mensagemDaApi(erro, 'Não foi possível salvar a configuração.')),
      });
  }
}
