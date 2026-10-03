import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { forkJoin, take } from 'rxjs';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { MessageModule } from 'primeng/message';
import { MultiSelectModule } from 'primeng/multiselect';
import { ProgressSpinnerModule } from 'primeng/progressspinner';
import { SelectModule } from 'primeng/select';

import {
  AdmissaoApiService,
  CargoAdmissao,
  DepartamentoAdmissao,
  EstadoCivil,
  JornadaTrabalhoAdmissao,
  RubricaAdmissao,
  Sexo,
  TipoContrato,
} from '../../../core/services/admissao-api.service';
import {
  ColaboradorAtivoDetalheResponse,
  ColaboradorAtivoResumoResponse,
  ColaboradoresApiService,
  HistoricoCadastralColaboradorResponse,
  HistoricoContratualResponse,
  MotivoAlteracaoContratual,
} from '../../../core/services/colaboradores-api.service';
import { AuthService } from '../../../core/services/auth.service';

interface Opcao<T extends string> {
  label: string;
  value: T;
}

@Component({
  selector: 'app-funcionarios-rh',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    ButtonModule,
    InputTextModule,
    MessageModule,
    MultiSelectModule,
    ProgressSpinnerModule,
    SelectModule,
  ],
  templateUrl: './rh.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FuncionariosRhComponent {
  private readonly formBuilder = inject(NonNullableFormBuilder);
  private readonly colaboradoresApi = inject(ColaboradoresApiService);
  private readonly admissaoApi = inject(AdmissaoApiService);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  readonly buscaForm = this.formBuilder.group({ busca: this.formBuilder.control('') });
  readonly dadosPessoaisForm = this.formBuilder.group({
    nomeCompleto: this.formBuilder.control('', [Validators.required, Validators.maxLength(150)]),
    sexo: this.formBuilder.control<Sexo | ''>('', Validators.required),
    estadoCivil: this.formBuilder.control<EstadoCivil | ''>('', Validators.required),
    cep: this.formBuilder.control('', [Validators.required, Validators.pattern(/^\d{5}-?\d{3}$/)]),
    logradouro: this.formBuilder.control('', [Validators.required, Validators.maxLength(160)]),
    numero: this.formBuilder.control('', [Validators.required, Validators.maxLength(20)]),
    complemento: this.formBuilder.control('', Validators.maxLength(100)),
    bairro: this.formBuilder.control('', [Validators.required, Validators.maxLength(100)]),
    cidade: this.formBuilder.control('', [Validators.required, Validators.maxLength(100)]),
    uf: this.formBuilder.control('', [Validators.required, Validators.pattern(/^[A-Z]{2}$/)]),
  });
  readonly contratoForm = this.formBuilder.group({
    cargoId: this.formBuilder.control(0, Validators.min(1)),
    departamentoId: this.formBuilder.control(0, Validators.min(1)),
    jornadaTrabalhoId: this.formBuilder.control(0, Validators.min(1)),
    tipoContrato: this.formBuilder.control<TipoContrato | ''>('', Validators.required),
    dataTerminoPrevista: this.formBuilder.control(''),
    remuneracaoAtual: this.formBuilder.control(0, Validators.min(0.01)),
    clausulaAssecuratoria: this.formBuilder.control(false),
    rubricaIds: this.formBuilder.control<number[]>([]),
    dataVigencia: this.formBuilder.control(this.dataAtual(), Validators.required),
    motivo: this.formBuilder.control<MotivoAlteracaoContratual | ''>('', Validators.required),
  });

  readonly sexoOptions: Opcao<Sexo>[] = [
    { label: 'Masculino', value: 'MASCULINO' },
    { label: 'Feminino', value: 'FEMININO' },
  ];
  readonly estadoCivilOptions: Opcao<EstadoCivil>[] = [
    { label: 'Solteiro(a)', value: 'SOLTEIRO' },
    { label: 'Casado(a)', value: 'CASADO' },
    { label: 'Divorciado(a)', value: 'DIVORCIADO' },
    { label: 'Viúvo(a)', value: 'VIUVO' },
    { label: 'Separado(a)', value: 'SEPARADO' },
  ];
  readonly tipoContratoOptions: Opcao<TipoContrato>[] = [
    { label: 'CLT por prazo indeterminado', value: 'CLT_PRAZO_INDETERMINADO' },
    { label: 'CLT por prazo determinado', value: 'CLT_PRAZO_DETERMINADO' },
    { label: 'Estágio', value: 'ESTAGIO' },
    { label: 'Jovem aprendiz', value: 'JOVEM_APRENDIZ' },
  ];
  readonly motivoOptions: Opcao<MotivoAlteracaoContratual>[] = [
    { label: 'Promoção', value: 'PROMOCAO' },
    { label: 'Transferência de unidade', value: 'TRANSFERENCIA_UNIDADE' },
    { label: 'Reajuste por convenção', value: 'REAJUSTE_CONVENCAO' },
    { label: 'Reajuste por mérito', value: 'REAJUSTE_MERITO' },
  ];

  readonly carregandoLista = signal(true);
  readonly carregandoDetalhe = signal(false);
  readonly salvandoPessoal = signal(false);
  readonly salvandoContrato = signal(false);
  readonly erro = signal('');
  readonly colaboradores = signal<ColaboradorAtivoResumoResponse[]>([]);
  readonly colaborador = signal<ColaboradorAtivoDetalheResponse | null>(null);
  readonly historicoCadastral = signal<HistoricoCadastralColaboradorResponse[]>([]);
  readonly historicoContratual = signal<HistoricoContratualResponse[]>([]);
  readonly cargos = signal<CargoAdmissao[]>([]);
  readonly departamentos = signal<DepartamentoAdmissao[]>([]);
  readonly jornadas = signal<JornadaTrabalhoAdmissao[]>([]);
  readonly rubricas = signal<RubricaAdmissao[]>([]);
  readonly podeAlterarDadosContratuaisPrivilegiados = this.authService.hasAnyRole('GESTOR_RH');

  constructor() {
    this.listar();
    this.carregarCatalogos();
  }

  listar(): void {
    this.erro.set('');
    this.carregandoLista.set(true);
    this.colaboradoresApi
      .listarAtivos(this.buscaForm.controls.busca.value.trim())
      .pipe(take(1))
      .subscribe({
        next: (colaboradores) => {
          this.carregandoLista.set(false);
          this.colaboradores.set(colaboradores);
        },
        error: (error: { status?: number; error?: { detail?: string } }) => {
          this.carregandoLista.set(false);
          this.erro.set(
            this.mensagemDeErro(error, 'Não foi possível listar os colaboradores ativos.'),
          );
        },
      });
  }

  selecionar(colaboradorId: number): void {
    if (this.carregandoDetalhe()) {
      return;
    }
    this.erro.set('');
    this.carregandoDetalhe.set(true);
    forkJoin({
      colaborador: this.colaboradoresApi.buscarAtivo(colaboradorId),
      historicoCadastral: this.colaboradoresApi.historicoCadastral(colaboradorId),
      historicoContratual: this.colaboradoresApi.historicoContratual(colaboradorId),
    })
      .pipe(take(1))
      .subscribe({
        next: ({ colaborador, historicoCadastral, historicoContratual }) => {
          this.carregandoDetalhe.set(false);
          this.colaborador.set(colaborador);
          this.historicoCadastral.set(historicoCadastral);
          this.historicoContratual.set(historicoContratual);
          this.preencherFormularios(colaborador);
        },
        error: (error: { status?: number; error?: { detail?: string } }) => {
          this.carregandoDetalhe.set(false);
          this.erro.set(this.mensagemDeErro(error, 'Não foi possível carregar o colaborador.'));
        },
      });
  }

  salvarDadosPessoais(): void {
    const colaborador = this.colaborador();
    if (!colaborador || this.salvandoPessoal()) {
      return;
    }
    this.dadosPessoaisForm.markAllAsTouched();
    if (this.dadosPessoaisForm.invalid) {
      return;
    }
    const dados = this.dadosPessoaisForm.getRawValue();
    this.salvandoPessoal.set(true);
    this.erro.set('');
    this.colaboradoresApi
      .atualizarDadosPessoais(colaborador.id, {
        ...dados,
        nomeCompleto: dados.nomeCompleto.trim(),
        cep: dados.cep.replace(/\D/g, ''),
        logradouro: dados.logradouro.trim(),
        numero: dados.numero.trim(),
        complemento: dados.complemento.trim() || null,
        bairro: dados.bairro.trim(),
        cidade: dados.cidade.trim(),
        uf: dados.uf.trim().toUpperCase(),
        sexo: dados.sexo as Sexo,
        estadoCivil: dados.estadoCivil as EstadoCivil,
      })
      .pipe(take(1))
      .subscribe({
        next: (atualizado) => {
          this.salvandoPessoal.set(false);
          this.colaborador.set(atualizado);
          this.preencherFormularios(atualizado);
          this.recarregarHistoricos(atualizado.id);
          this.listar();
        },
        error: (error: { status?: number; error?: { detail?: string } }) => {
          this.salvandoPessoal.set(false);
          this.erro.set(this.mensagemDeErro(error, 'Não foi possível salvar os dados pessoais.'));
        },
      });
  }

  salvarContrato(): void {
    const colaborador = this.colaborador();
    if (!colaborador || this.salvandoContrato()) {
      return;
    }
    this.contratoForm.markAllAsTouched();
    if (this.contratoForm.invalid) {
      return;
    }
    const dados = this.contratoForm.getRawValue();
    this.salvandoContrato.set(true);
    this.erro.set('');
    this.colaboradoresApi
      .atualizarContrato(colaborador.id, {
        ...dados,
        tipoContrato: dados.tipoContrato as TipoContrato,
        dataTerminoPrevista: dados.dataTerminoPrevista || null,
        motivo: dados.motivo as MotivoAlteracaoContratual,
      })
      .pipe(take(1))
      .subscribe({
        next: (atualizado) => {
          this.salvandoContrato.set(false);
          this.colaborador.set(atualizado);
          this.preencherFormularios(atualizado);
          this.recarregarHistoricos(atualizado.id);
          this.listar();
        },
        error: (error: { status?: number; error?: { detail?: string } }) => {
          this.salvandoContrato.set(false);
          this.erro.set(
            this.mensagemDeErro(error, 'Não foi possível registrar a alteração contratual.'),
          );
        },
      });
  }

  irParaDocumentos(): void {
    const colaborador = this.colaborador();
    if (colaborador) {
      this.router.navigate(['/rh/admissoes', colaborador.id, 'documentos']);
    }
  }

  formatarData(data: string): string {
    return new Intl.DateTimeFormat('pt-BR', { timeZone: 'UTC' }).format(
      new Date(`${data}T00:00:00Z`),
    );
  }

  formatarInstante(data: string): string {
    return new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' }).format(
      new Date(data),
    );
  }

  formatarMoeda(valor: number): string {
    return new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(valor);
  }

  rubricasDoHistorico(item: HistoricoContratualResponse): string {
    return item.rubricas.map((rubrica) => rubrica.descricao).join(', ') || '—';
  }

  formatarSnapshot(snapshot: string): string {
    try {
      return JSON.stringify(JSON.parse(snapshot), null, 2);
    } catch {
      return snapshot;
    }
  }

  private carregarCatalogos(): void {
    forkJoin({
      cargos: this.admissaoApi.listarCargos(),
      departamentos: this.admissaoApi.listarDepartamentos(),
      jornadas: this.admissaoApi.listarJornadasTrabalho(),
      rubricas: this.admissaoApi.listarRubricas(),
    })
      .pipe(take(1))
      .subscribe({
        next: ({ cargos, departamentos, jornadas, rubricas }) => {
          this.cargos.set(cargos.filter((cargo) => cargo.ativo));
          this.departamentos.set(departamentos);
          this.jornadas.set(jornadas.filter((jornada) => jornada.ativo));
          this.rubricas.set(rubricas.filter((rubrica) => rubrica.ativo));
        },
        error: () =>
          this.erro.set('Não foi possível carregar os catálogos para edição contratual.'),
      });
  }

  private preencherFormularios(colaborador: ColaboradorAtivoDetalheResponse): void {
    this.dadosPessoaisForm.patchValue({
      nomeCompleto: colaborador.nomeCompleto,
      sexo: colaborador.sexo,
      estadoCivil: colaborador.estadoCivil,
      cep: colaborador.cep,
      logradouro: colaborador.logradouro,
      numero: colaborador.numero,
      complemento: colaborador.complemento ?? '',
      bairro: colaborador.bairro,
      cidade: colaborador.cidade,
      uf: colaborador.uf,
    });
    this.contratoForm.patchValue({
      cargoId: colaborador.contrato.cargoId,
      departamentoId: colaborador.contrato.departamentoId,
      jornadaTrabalhoId: colaborador.contrato.jornadaTrabalhoId,
      tipoContrato: colaborador.contrato.tipoContrato,
      dataTerminoPrevista: colaborador.contrato.dataTerminoPrevista ?? '',
      remuneracaoAtual: colaborador.contrato.remuneracaoAtual,
      clausulaAssecuratoria: colaborador.contrato.clausulaAssecuratoria,
      rubricaIds: colaborador.contrato.rubricas.map((rubrica) => rubrica.rubricaId),
      dataVigencia: this.dataAtual(),
      motivo: '',
    });
  }

  private recarregarHistoricos(colaboradorId: number): void {
    forkJoin({
      historicoCadastral: this.colaboradoresApi.historicoCadastral(colaboradorId),
      historicoContratual: this.colaboradoresApi.historicoContratual(colaboradorId),
    })
      .pipe(take(1))
      .subscribe({
        next: ({ historicoCadastral, historicoContratual }) => {
          this.historicoCadastral.set(historicoCadastral);
          this.historicoContratual.set(historicoContratual);
        },
        error: () =>
          this.erro.set(
            'A alteração foi salva, mas não foi possível atualizar o histórico exibido.',
          ),
      });
  }

  private dataAtual(): string {
    const agora = new Date();
    const deslocamento = agora.getTimezoneOffset() * 60_000;
    return new Date(agora.getTime() - deslocamento).toISOString().slice(0, 10);
  }

  private mensagemDeErro(
    error: { status?: number; error?: { detail?: string } },
    fallback: string,
  ): string {
    if (error.status === 401 || error.status === 403) {
      return 'Sua sessão não tem permissão para gerenciar colaboradores.';
    }
    return error.error?.detail ?? fallback;
  }
}
