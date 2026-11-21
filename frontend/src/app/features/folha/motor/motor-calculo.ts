import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { InputTextModule } from 'primeng/inputtext';
import { MessageModule } from 'primeng/message';
import { SelectModule } from 'primeng/select';
import { TableModule } from 'primeng/table';
import { TextareaModule } from 'primeng/textarea';
import { Observable, finalize } from 'rxjs';

import { AuthService } from '../../../core/services/auth.service';
import { FolhaApiService } from '../folha-api.service';
import {
  TipoRubrica,
  TipoVariavel,
  VariavelRequest,
  VariavelResponse,
  mensagemDaApi,
} from '../folha-api.models';
import {
  FaixaTabela,
  TabelaExpressao,
  gerarExpressaoTabela,
  lerExpressaoTabela,
  numero,
  validarTabela,
} from './expressao-tabela';
import { MotorGrafoComponent } from './motor-grafo';

const TIPOS_CALCULADOS: TipoVariavel[] = ['CALCULO', 'CALCULO_CONTRATUAL'];

export const ROTULO_TIPO: Record<TipoVariavel, string> = {
  ENTRADA: 'Entrada do mês',
  CONTRATUAL: 'Valor do contrato',
  CALCULO: 'Cálculo',
  CALCULO_CONTRATUAL: 'Cálculo por contrato',
};

/** Faixa como editada na tela: alíquota em percentual (7,5) em vez de fração (0.075). */
interface FaixaEditavel {
  limite: number | null;
  tipo: 'PERCENTUAL' | 'FIXO';
  percentual: number | null;
  deducao: number | null;
  valor: number | null;
}

/**
 * Tela única do motor (HU047–HU049): variáveis, rubricas (variáveis com tipo de rubrica),
 * expressões com #NOME e o editor de tabela. A validação final é do backend.
 */
@Component({
  selector: 'app-motor-calculo',
  imports: [
    FormsModule,
    ReactiveFormsModule,
    ButtonModule,
    DialogModule,
    InputTextModule,
    MessageModule,
    SelectModule,
    TableModule,
    TextareaModule,
    MotorGrafoComponent,
  ],
  templateUrl: './motor-calculo.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MotorCalculoComponent {
  private readonly api = inject(FolhaApiService);
  private readonly destroyRef = inject(DestroyRef);
  /** Esconde as ações de escrita; o backend também as recusa a quem não é GESTOR_RH. */
  readonly podeEditar = inject(AuthService).hasAnyRole('GESTOR_RH');

  readonly variaveis = signal<VariavelResponse[]>([]);
  readonly filtro = signal('');
  readonly carregando = signal(true);
  readonly salvando = signal(false);
  readonly mensagemSucesso = signal('');
  readonly mensagemErro = signal('');
  readonly erroDialogo = signal('');
  readonly dialogo = signal(false);
  readonly editando = signal<VariavelResponse | null>(null);
  readonly paraExcluir = signal<VariavelResponse | null>(null);
  readonly modoTabela = signal(false);
  readonly erroTabela = signal('');

  readonly form = inject(FormBuilder).nonNullable.group({
    nome: [
      '',
      [Validators.required, Validators.maxLength(100), Validators.pattern(/^[A-Z][A-Z0-9_]*$/)],
    ],
    tipo: ['CALCULO' as TipoVariavel, Validators.required],
    tipoRubrica: [null as TipoRubrica | null],
    flagObrigatoria: [false],
    expressao: ['', Validators.maxLength(2000)],
  });

  tabelaBase = '';
  tabelaFator: string | null = null;
  faixas: FaixaEditavel[] = [];
  referenciaSelecionada: string | null = null;

  readonly tipos = (Object.keys(ROTULO_TIPO) as TipoVariavel[]).map((value) => ({
    label: ROTULO_TIPO[value],
    value,
  }));
  readonly rubricas = [
    { label: 'Não é rubrica', value: null },
    { label: 'Provento', value: 'PROVENTO' },
    { label: 'Desconto', value: 'DESCONTO' },
    { label: 'Informativo', value: 'INFORMATIVO' },
  ];
  readonly tiposFaixa = [
    { label: 'Percentual', value: 'PERCENTUAL' },
    { label: 'Valor fixo', value: 'FIXO' },
  ];

  readonly variaveisFiltradas = computed(() => {
    const termo = this.filtro().trim().toUpperCase();
    const ordem = Object.keys(ROTULO_TIPO);
    return this.variaveis()
      .filter((v) => !termo || v.nome.includes(termo) || (v.expressao ?? '').includes(termo))
      .sort(
        (a, b) => ordem.indexOf(a.tipo) - ordem.indexOf(b.tipo) || a.nome.localeCompare(b.nome),
      );
  });
  /** Nomes que podem ser usados na expressão (todas menos a própria variável). */
  readonly nomesDisponiveis = computed(() =>
    this.variaveis()
      .filter((v) => v.id !== this.editando()?.id)
      .map((v) => ({ label: v.nome, value: v.nome })),
  );

  rotuloTipo(tipo: TipoVariavel): string {
    return ROTULO_TIPO[tipo];
  }

  constructor() {
    this.carregar();
  }

  carregar(): void {
    this.carregando.set(true);
    this.api
      .listarVariaveis()
      .pipe(
        finalize(() => this.carregando.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (variaveis) => this.variaveis.set(variaveis),
        error: (erro: unknown) =>
          this.mensagemErro.set(
            mensagemDaApi(erro, 'Não foi possível carregar o motor de cálculo.'),
          ),
      });
  }

  ehCalculada(tipo: TipoVariavel | null | undefined): boolean {
    return tipo !== null && tipo !== undefined && TIPOS_CALCULADOS.includes(tipo);
  }

  ehReservada(variavel: VariavelResponse): boolean {
    return variavel.nome === 'REMUNERACAO';
  }

  abrirCriacao(): void {
    this.editando.set(null);
    this.form.reset({
      nome: '',
      tipo: 'CALCULO',
      tipoRubrica: null,
      flagObrigatoria: false,
      expressao: '',
    });
    this.prepararTabela(null);
    this.erroDialogo.set('');
    this.dialogo.set(true);
  }

  abrirEdicao(variavel: VariavelResponse): void {
    this.editando.set(variavel);
    this.form.reset({
      nome: variavel.nome,
      tipo: variavel.tipo,
      tipoRubrica: variavel.tipoRubrica,
      flagObrigatoria: variavel.flagObrigatoria,
      expressao: variavel.expressao ?? '',
    });
    this.prepararTabela(lerExpressaoTabela(variavel.expressao ?? ''));
    this.erroDialogo.set('');
    this.dialogo.set(true);
  }

  abrirPorNome(nome: string): void {
    const variavel = this.variaveis().find((v) => v.nome === nome);
    if (variavel && this.podeEditar) {
      this.abrirEdicao(variavel);
    }
  }

  inserirReferencia(): void {
    if (!this.referenciaSelecionada) {
      return;
    }
    const atual = this.form.controls.expressao.value;
    const separador = atual && !/\s$/.test(atual) ? ' ' : '';
    this.form.controls.expressao.setValue(`${atual}${separador}#${this.referenciaSelecionada}`);
    this.referenciaSelecionada = null;
  }

  alternarModoTabela(): void {
    if (!this.modoTabela() && !this.faixas.length) {
      this.prepararTabela(null);
      this.faixas = [this.novaFaixa(), { ...this.novaFaixa(), limite: null }];
    }
    this.erroTabela.set('');
    this.modoTabela.update((ativo) => !ativo);
  }

  adicionarFaixa(): void {
    this.faixas.splice(this.faixas.length - 1, 0, this.novaFaixa());
  }

  removerFaixa(indice: number): void {
    this.faixas.splice(indice, 1);
  }

  /** Converte a tabela em ternário e coloca o resultado no campo da expressão. */
  aplicarTabela(): boolean {
    const tabela = this.tabelaEditada();
    const problema = validarTabela(tabela);
    if (problema) {
      this.erroTabela.set(problema);
      return false;
    }
    this.erroTabela.set('');
    this.form.controls.expressao.setValue(gerarExpressaoTabela(tabela));
    return true;
  }

  salvar(): void {
    this.form.markAllAsTouched();
    if (this.modoTabela() && !this.aplicarTabela()) {
      return;
    }
    if (this.form.invalid || this.salvando()) {
      return;
    }
    const valor = this.form.getRawValue();
    const calculada = this.ehCalculada(valor.tipo);
    if (calculada && !valor.expressao.trim()) {
      this.erroDialogo.set('Cálculos precisam de uma expressão.');
      return;
    }
    const request: VariavelRequest = {
      nome: valor.nome,
      tipo: valor.tipo,
      tipoRubrica: valor.tipoRubrica,
      flagObrigatoria: valor.tipo === 'ENTRADA' && valor.flagObrigatoria,
      expressao: calculada ? valor.expressao.trim() : null,
    };
    const editando = this.editando();
    const operacao = editando
      ? this.api.atualizarVariavel(editando.id, request)
      : this.api.criarVariavel(request);
    this.executar(
      operacao,
      editando ? `${request.nome} atualizada.` : `${request.nome} criada.`,
      true,
    );
  }

  alternarObrigatoriedade(variavel: VariavelResponse): void {
    this.executar(
      this.api.alternarObrigatoriedade(variavel.id),
      `${variavel.nome} agora é ${variavel.flagObrigatoria ? 'opcional' : 'obrigatória'} nos envios.`,
      false,
    );
  }

  excluir(): void {
    const variavel = this.paraExcluir();
    if (!variavel) {
      return;
    }
    this.paraExcluir.set(null);
    this.executar(this.api.excluirVariavel(variavel.id), `${variavel.nome} excluída.`, false);
  }

  private executar(operacao: Observable<unknown>, sucesso: string, noDialogo: boolean): void {
    if (this.salvando()) {
      return;
    }
    this.salvando.set(true);
    this.erroDialogo.set('');
    this.mensagemErro.set('');
    this.mensagemSucesso.set('');
    operacao
      .pipe(
        finalize(() => this.salvando.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: () => {
          this.dialogo.set(false);
          this.mensagemSucesso.set(sucesso);
          this.carregar();
        },
        // 409/422 trazem o motivo do backend: ciclo, referência desconhecida, construção não permitida.
        error: (erro: unknown) => {
          const mensagem = mensagemDaApi(erro, 'Não foi possível salvar a alteração.');
          if (noDialogo) {
            this.erroDialogo.set(mensagem);
          } else {
            this.mensagemErro.set(mensagem);
          }
        },
      });
  }

  private prepararTabela(tabela: TabelaExpressao | null): void {
    this.modoTabela.set(tabela !== null);
    this.erroTabela.set('');
    this.tabelaBase = tabela?.base ?? '';
    this.tabelaFator = tabela?.fator ?? null;
    this.faixas = (tabela?.faixas ?? []).map((faixa) => ({
      limite: faixa.limite,
      tipo: faixa.tipo,
      percentual: faixa.tipo === 'PERCENTUAL' ? Number(numero(faixa.aliquota * 100)) : null,
      deducao: faixa.tipo === 'PERCENTUAL' ? faixa.deducao : null,
      valor: faixa.tipo === 'FIXO' ? faixa.valor : null,
    }));
  }

  private tabelaEditada(): TabelaExpressao {
    const paraNumero = (valor: number | null | string) =>
      valor === null || valor === '' ? NaN : Number(valor);
    return {
      base: this.tabelaBase,
      fator: this.tabelaFator || null,
      faixas: this.faixas.map((faixa, indice): FaixaTabela => ({
        limite: indice === this.faixas.length - 1 ? null : paraNumero(faixa.limite),
        tipo: faixa.tipo,
        aliquota: faixa.tipo === 'PERCENTUAL' ? paraNumero(faixa.percentual) / 100 : 0,
        deducao: faixa.tipo === 'PERCENTUAL' ? paraNumero(faixa.deducao ?? 0) : 0,
        valor: faixa.tipo === 'FIXO' ? paraNumero(faixa.valor) : 0,
      })),
    };
  }

  private novaFaixa(): FaixaEditavel {
    return { limite: null, tipo: 'PERCENTUAL', percentual: null, deducao: 0, valor: null };
  }
}
