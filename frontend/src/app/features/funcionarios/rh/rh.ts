import { HoleritesColaboradorComponent } from '../../folha/holerites-colaborador';
import { ConfiguracaoFolhaContratoComponent } from '../../folha/configuracao-folha-contrato';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  Injector,
  afterNextRender,
  computed,
  effect,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { AssistenteContextoService } from '../../../core/assistente/assistente-contexto.service';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { catchError, forkJoin, of, take } from 'rxjs';
import {
  ColaboradorInstitucional,
  OrganogramaApiService,
} from '../organograma/organograma-api.service';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { InputNumberModule } from 'primeng/inputnumber';
import { InputMaskModule } from 'primeng/inputmask';
import { MessageModule } from 'primeng/message';
import { ProgressSpinnerModule } from 'primeng/progressspinner';
import { SelectModule } from 'primeng/select';
import { DialogModule } from 'primeng/dialog';

import {
  AdmissaoApiService,
  CargoAdmissao,
  DepartamentoAdmissao,
  EstadoCivil,
  JornadaTrabalhoAdmissao,
  GrauParentesco,
  Sexo,
  TipoContrato,
} from '../../../core/services/admissao-api.service';
import {
  ColaboradorAtivoDetalheResponse,
  ColaboradorAtivoResumoResponse,
  ColaboradoresApiService,
  DependenteColaboradorRequest,
  DependenteColaboradorResponse,
  HistoricoCadastralColaboradorResponse,
  HistoricoContratualResponse,
  MotivoAlteracaoContratual,
} from '../../../core/services/colaboradores-api.service';
import { AuthService } from '../../../core/services/auth.service';
import { ColaboradorAvatarComponent } from '../../../core/components/colaborador-avatar';
import {
  cpfValidator,
  decimalValidator,
  dateValidator,
  textoObrigatorio,
  UF_PATTERN,
  TELEFONE_PATTERN,
  formatTelefone,
  formatCpf,
  formatCep,
  temAteQuatorzeAnos,
  pastDateValidator,
} from '../../../core/forms/input.validators';

interface Opcao<T extends string> {
  label: string;
  value: T;
}

const ROTULOS_CADASTRO: Record<string, string> = {
  nomeCompleto: 'Nome',
  sexo: 'Sexo',
  estadoCivil: 'Estado civil',
  rg: 'RG',
  emailPessoal: 'E-mail',
  telefone: 'Telefone',
  cep: 'CEP',
  logradouro: 'Logradouro',
  numero: 'Número',
  complemento: 'Complemento',
  bairro: 'Bairro',
  cidade: 'Cidade',
  uf: 'UF',
};

function lerSnapshot(snapshot: string): Record<string, unknown> {
  try {
    const valor = JSON.parse(snapshot);
    return valor && typeof valor === 'object' ? valor : {};
  } catch {
    return {};
  }
}

function formatarValorCadastro(campo: string, valor: unknown): string {
  if (valor === null || valor === undefined || valor === '') return '—';
  const texto = String(valor);
  if (campo === 'telefone') return formatTelefone(texto);
  if (campo === 'cep') return formatCep(texto);
  return texto;
}

@Component({
  selector: 'app-funcionarios-rh',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    ButtonModule,
    InputTextModule,
    InputNumberModule,
    InputMaskModule,
    MessageModule,
    ProgressSpinnerModule,
    SelectModule,
    DialogModule,
    ColaboradorAvatarComponent,
    ConfiguracaoFolhaContratoComponent,
    HoleritesColaboradorComponent,
  ],
  templateUrl: './rh.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FuncionariosRhComponent {
  private readonly formBuilder = inject(NonNullableFormBuilder);
  private readonly colaboradoresApi = inject(ColaboradoresApiService);
  private readonly admissaoApi = inject(AdmissaoApiService);
  private readonly organogramaApi = inject(OrganogramaApiService);
  readonly institucional = signal<ColaboradorInstitucional | null>(null);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private readonly injector = inject(Injector);
  private readonly campoFoto = viewChild<ElementRef<HTMLInputElement>>('campoFoto');
  readonly arquivoFoto = signal<File | null>(null);
  readonly previaFoto = signal('');
  readonly salvandoFoto = signal(false);
  readonly confirmandoRemocaoFoto = signal(false);
  readonly erroFoto = signal('');
  readonly sucessoFoto = signal('');

  readonly buscaForm = this.formBuilder.group({ busca: this.formBuilder.control('') });
  readonly dadosPessoaisForm = this.formBuilder.group({
    nomeCompleto: this.formBuilder.control('', [textoObrigatorio, Validators.maxLength(150)]),
    sexo: this.formBuilder.control<Sexo | ''>('', Validators.required),
    estadoCivil: this.formBuilder.control<EstadoCivil | ''>('', Validators.required),
    rg: this.formBuilder.control('', Validators.maxLength(20)),
    emailPessoal: this.formBuilder.control('', [
      Validators.required,
      Validators.email,
      Validators.maxLength(254),
    ]),
    telefone: this.formBuilder.control('', [
      Validators.maxLength(20),
      Validators.pattern(TELEFONE_PATTERN),
    ]),
    cep: this.formBuilder.control('', [Validators.required, Validators.pattern(/^\d{5}-?\d{3}$/)]),
    logradouro: this.formBuilder.control('', [textoObrigatorio, Validators.maxLength(160)]),
    numero: this.formBuilder.control('', [textoObrigatorio, Validators.maxLength(20)]),
    complemento: this.formBuilder.control('', Validators.maxLength(100)),
    bairro: this.formBuilder.control('', [textoObrigatorio, Validators.maxLength(100)]),
    cidade: this.formBuilder.control('', [textoObrigatorio, Validators.maxLength(100)]),
    uf: this.formBuilder.control('', [Validators.required, Validators.pattern(UF_PATTERN)]),
  });
  readonly contratoForm = this.formBuilder.group({
    cargoId: this.formBuilder.control(0, Validators.min(1)),
    departamentoId: this.formBuilder.control(0, Validators.min(1)),
    jornadaTrabalhoId: this.formBuilder.control(0, Validators.min(1)),
    tipoContrato: this.formBuilder.control<TipoContrato | ''>('', Validators.required),
    dataTerminoPrevista: this.formBuilder.control('', dateValidator()),
    remuneracaoAtual: this.formBuilder.control(0, [
      Validators.required,
      Validators.min(0.01),
      decimalValidator(2),
    ]),
    clausulaAssecuratoria: this.formBuilder.control(false),
    dataVigencia: this.formBuilder.control(this.dataAtual(), [
      Validators.required,
      dateValidator(),
    ]),
    motivo: this.formBuilder.control<MotivoAlteracaoContratual | ''>('', Validators.required),
  });
  readonly dependenteForm = this.formBuilder.group({
    nomeCompleto: this.formBuilder.control('', [textoObrigatorio, Validators.maxLength(150)]),
    cpf: this.formBuilder.control('', [Validators.required, cpfValidator()]),
    dataNascimento: this.formBuilder.control('', [Validators.required, pastDateValidator()]),
    grauParentesco: this.formBuilder.control<GrauParentesco | ''>('', Validators.required),
    incideIrrf: this.formBuilder.control(false),
    elegivelSalarioFamilia: this.formBuilder.control(false),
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
  readonly parentescoOptions: Opcao<GrauParentesco>[] = [
    { label: 'Cônjuge', value: 'CONJUGE' },
    { label: 'Filho(a)', value: 'FILHO_A' },
    { label: 'Enteado(a)', value: 'ENTEADO_A' },
    { label: 'Pai ou mãe', value: 'PAI_MAE' },
    { label: 'Outro', value: 'OUTRO' },
  ];

  readonly carregandoLista = signal(true);
  readonly carregandoDetalhe = signal(false);
  readonly salvandoPessoal = signal(false);
  readonly revisaoDadosPessoaisVisivel = signal(false);
  readonly salvandoContrato = signal(false);
  readonly carregandoDependentes = signal(false);
  readonly salvandoDependente = signal(false);
  readonly dialogDependenteVisivel = signal(false);
  readonly dependenteEmEdicao = signal<DependenteColaboradorResponse | null>(null);
  readonly confirmandoInativacao = signal<DependenteColaboradorResponse | null>(null);
  readonly erro = signal('');
  readonly colaboradores = signal<ColaboradorAtivoResumoResponse[]>([]);
  readonly colaborador = signal<ColaboradorAtivoDetalheResponse | null>(null);
  readonly historicoCadastral = signal<HistoricoCadastralColaboradorResponse[]>([]);
  readonly historicoContratual = signal<HistoricoContratualResponse[]>([]);
  readonly dependentes = signal<DependenteColaboradorResponse[]>([]);
  readonly cargos = signal<CargoAdmissao[]>([]);
  readonly departamentos = signal<DepartamentoAdmissao[]>([]);
  private readonly todasJornadas = signal<JornadaTrabalhoAdmissao[]>([]);
  // Jornadas ativas e, se estiver inativa, a do contrato atual (o select não fica vazio).
  readonly jornadas = computed(() => {
    const atual = this.colaborador()?.contrato.jornadaTrabalhoId;
    return this.todasJornadas()
      .filter((jornada) => jornada.ativo || jornada.id === atual)
      .map((jornada) =>
        jornada.ativo ? jornada : { ...jornada, descricao: `${jornada.descricao} (inativa)` },
      );
  });
  readonly sucessoContrato = signal('');
  private readonly rotulosContrato: Record<string, string> = {
    cargoId: 'cargo',
    departamentoId: 'departamento',
    jornadaTrabalhoId: 'jornada',
    tipoContrato: 'tipo de contrato',
    dataTerminoPrevista: 'término previsto',
    remuneracaoAtual: 'remuneração',
    dataVigencia: 'início da nova vigência',
    motivo: 'motivo',
  };
  readonly podeAlterarDadosContratuaisPrivilegiados = this.authService.hasAnyRole('GESTOR_RH');

  constructor() {
    const assistente = inject(AssistenteContextoService);
    effect(() => {
      const carregando = this.carregandoDetalhe();
      const contratoId = carregando ? null : (this.colaborador()?.contrato.id ?? null);
      assistente.registrar(
        this,
        `contrato-oficial:${carregando ? 'carregando' : (contratoId ?? '')}`,
        () => ({ contratoId, variavelAlvo: null }),
      );
    });
    this.destroyRef.onDestroy(() => assistente.liberar(this));
    this.destroyRef.onDestroy(() => this.descartarFoto());
    this.listar();
    this.carregarCatalogos();
    this.dependenteForm.controls.dataNascimento.valueChanges.subscribe(() =>
      this.atualizarElegibilidadeDependente(),
    );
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
    if (this.carregandoDetalhe() || this.salvandoFoto()) {
      return;
    }
    this.descartarFoto();
    this.erroFoto.set('');
    this.sucessoFoto.set('');
    this.sucessoContrato.set('');
    this.confirmandoRemocaoFoto.set(false);
    this.erro.set('');
    this.carregandoDetalhe.set(true);
    this.carregandoDependentes.set(true);
    forkJoin({
      colaborador: this.colaboradoresApi.buscarAtivo(colaboradorId),
      historicoCadastral: this.colaboradoresApi.historicoCadastral(colaboradorId),
      historicoContratual: this.colaboradoresApi.historicoContratual(colaboradorId),
      dependentes: this.colaboradoresApi.listarDependentes(colaboradorId),
      institucional: this.organogramaApi.perfil(colaboradorId).pipe(catchError(() => of(null))),
    })
      .pipe(take(1))
      .subscribe({
        next: ({
          colaborador,
          historicoCadastral,
          historicoContratual,
          dependentes,
          institucional,
        }) => {
          this.institucional.set(institucional);
          this.carregandoDetalhe.set(false);
          this.carregandoDependentes.set(false);
          this.colaborador.set(colaborador);
          this.historicoCadastral.set(historicoCadastral);
          this.historicoContratual.set(historicoContratual);
          this.dependentes.set(dependentes);
          this.preencherFormularios(colaborador);
        },
        error: (error: { status?: number; error?: { detail?: string } }) => {
          this.carregandoDetalhe.set(false);
          this.carregandoDependentes.set(false);
          this.erro.set(this.mensagemDeErro(error, 'Não foi possível carregar o colaborador.'));
        },
      });
  }

  solicitarRevisaoDadosPessoais(): void {
    const colaborador = this.colaborador();
    if (!colaborador || this.salvandoPessoal()) {
      return;
    }
    this.dadosPessoaisForm.markAllAsTouched();
    if (this.dadosPessoaisForm.invalid) {
      return;
    }
    this.revisaoDadosPessoaisVisivel.set(true);
  }

  escolherFoto(evento: Event): void {
    const campo = evento.target as HTMLInputElement;
    const arquivo = campo.files?.[0];
    campo.value = '';
    this.descartarFoto();
    this.erroFoto.set('');
    this.sucessoFoto.set('');
    this.confirmandoRemocaoFoto.set(false);
    if (!arquivo) return;
    if (
      !['image/jpeg', 'image/png'].includes(arquivo.type) ||
      arquivo.size > 2 * 1024 * 1024 ||
      !arquivo.size
    ) {
      this.erroFoto.set('Selecione uma foto JPEG ou PNG de até 2 MB.');
      return;
    }
    this.arquivoFoto.set(arquivo);
    this.previaFoto.set(URL.createObjectURL(arquivo));
  }

  descartarFoto(restaurarFoco = false): void {
    if (this.previaFoto()) URL.revokeObjectURL(this.previaFoto());
    this.previaFoto.set('');
    this.arquivoFoto.set(null);
    if (restaurarFoco) this.focarFoto();
  }

  focarFoto(): void {
    afterNextRender(() => this.campoFoto()?.nativeElement.focus(), { injector: this.injector });
  }

  salvarFoto(): void {
    const pessoa = this.colaborador();
    const arquivo = this.arquivoFoto();
    if (!pessoa || !arquivo || this.salvandoFoto() || this.carregandoDetalhe()) return;
    this.salvandoFoto.set(true);
    this.erroFoto.set('');
    this.sucessoFoto.set('');
    this.colaboradoresApi
      .enviarFoto(pessoa.id, arquivo, pessoa.fotoVersao)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: ({ versao }) => {
          this.aplicarVersaoFoto(pessoa.id, versao);
          this.descartarFoto(true);
          this.salvandoFoto.set(false);
          this.sucessoFoto.set('Foto atualizada.');
        },
        error: (erro: { status?: number; error?: { detail?: string } }) => this.falhaFoto(erro),
      });
  }

  removerFoto(): void {
    const pessoa = this.colaborador();
    if (
      !pessoa?.fotoVersao ||
      this.salvandoFoto() ||
      this.carregandoDetalhe() ||
      !this.confirmandoRemocaoFoto()
    )
      return;
    this.salvandoFoto.set(true);
    this.erroFoto.set('');
    this.sucessoFoto.set('');
    this.colaboradoresApi
      .removerFoto(pessoa.id, pessoa.fotoVersao)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.aplicarVersaoFoto(pessoa.id, null);
          this.descartarFoto(true);
          this.confirmandoRemocaoFoto.set(false);
          this.salvandoFoto.set(false);
          this.sucessoFoto.set('Foto removida.');
        },
        error: (erro: { status?: number; error?: { detail?: string } }) => this.falhaFoto(erro),
      });
  }

  private aplicarVersaoFoto(id: number, versao: string | null): void {
    this.colaborador.update((pessoa) =>
      pessoa?.id === id ? { ...pessoa, fotoVersao: versao } : pessoa,
    );
    this.colaboradores.update((pessoas) =>
      pessoas.map((p) => (p.id === id ? { ...p, fotoVersao: versao } : p)),
    );
  }

  private falhaFoto(erro: { status?: number; error?: { detail?: string } }): void {
    this.salvandoFoto.set(false);
    this.confirmandoRemocaoFoto.set(false);
    this.erroFoto.set(
      this.mensagemDeErro(erro, 'Não foi possível alterar a foto. A foto anterior foi preservada.'),
    );
  }

  cancelarRevisaoDadosPessoais(): void {
    if (!this.salvandoPessoal()) {
      this.revisaoDadosPessoaisVisivel.set(false);
    }
  }

  confirmarAtualizacaoDadosPessoais(): void {
    const colaborador = this.colaborador();
    if (!colaborador || this.salvandoPessoal() || this.dadosPessoaisForm.invalid) {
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
        rg: dados.rg.trim() || null,
        emailPessoal: dados.emailPessoal.trim(),
        telefone: dados.telefone.replace(/\D/g, '') || null,
        sexo: dados.sexo as Sexo,
        estadoCivil: dados.estadoCivil as EstadoCivil,
      })
      .pipe(take(1))
      .subscribe({
        next: (atualizado) => {
          this.salvandoPessoal.set(false);
          this.revisaoDadosPessoaisVisivel.set(false);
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

  camposPessoaisAlterados(): Array<{ rotulo: string; anterior: string; novo: string }> {
    const colaborador = this.colaborador();
    if (!colaborador) {
      return [];
    }
    const dados = this.dadosPessoaisForm.getRawValue();
    const campos = [
      ['Nome completo', colaborador.nomeCompleto, dados.nomeCompleto],
      ['Sexo', colaborador.sexo, dados.sexo],
      ['Estado civil', colaborador.estadoCivil, dados.estadoCivil],
      ['RG', colaborador.rg, dados.rg],
      ['Telefone', formatTelefone(colaborador.telefone ?? ''), formatTelefone(dados.telefone)],
      ['E-mail pessoal', colaborador.emailPessoal, dados.emailPessoal],
      ['CEP', formatCep(colaborador.cep), formatCep(dados.cep)],
      ['Logradouro', colaborador.logradouro, dados.logradouro],
      ['Número', colaborador.numero, dados.numero],
      ['Complemento', colaborador.complemento, dados.complemento],
      ['Bairro', colaborador.bairro, dados.bairro],
      ['Cidade', colaborador.cidade, dados.cidade],
      ['UF', colaborador.uf, dados.uf],
    ] as const;
    return campos
      .filter(([, anterior, novo]) => (anterior ?? '').trim() !== novo.trim())
      .map(([rotulo, anterior, novo]) => ({
        rotulo,
        anterior: anterior?.trim() || '—',
        novo: novo.trim() || '—',
      }));
  }

  datasContratuaisInvalidas(): boolean {
    const colaborador = this.colaborador();
    const { dataVigencia, dataTerminoPrevista } = this.contratoForm.getRawValue();
    return Boolean(
      colaborador &&
      dataVigencia &&
      (dataVigencia < colaborador.contrato.dataAdmissao ||
        (dataTerminoPrevista && dataTerminoPrevista <= dataVigencia)),
    );
  }

  faixaSalarialInvalida(): boolean {
    const { cargoId, remuneracaoAtual } = this.contratoForm.getRawValue();
    const cargo = this.cargos().find((item) => item.id === cargoId);
    return Boolean(
      cargo && (remuneracaoAtual < cargo.pisoSalarial || remuneracaoAtual > cargo.tetoSalarial),
    );
  }

  salvarContrato(): void {
    const colaborador = this.colaborador();
    if (!colaborador || this.salvandoContrato()) {
      return;
    }
    this.contratoForm.markAllAsTouched();
    if (
      this.contratoForm.invalid ||
      this.datasContratuaisInvalidas() ||
      this.faixaSalarialInvalida()
    ) {
      return;
    }
    const dados = this.contratoForm.getRawValue();
    this.salvandoContrato.set(true);
    this.erro.set('');
    this.sucessoContrato.set('');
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
          this.contratoForm.markAsPristine();
          this.contratoForm.markAsUntouched();
          this.sucessoContrato.set(
            `Alteração contratual registrada com vigência a partir de ${this.formatarData(dados.dataVigencia)}.`,
          );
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

  abrirNovoDependente(): void {
    this.dependenteEmEdicao.set(null);
    this.dependenteForm.reset({
      nomeCompleto: '',
      cpf: '',
      dataNascimento: '',
      grauParentesco: '',
      incideIrrf: false,
      elegivelSalarioFamilia: false,
    });
    this.atualizarElegibilidadeDependente();
    this.dialogDependenteVisivel.set(true);
  }

  abrirEdicaoDependente(dependente: DependenteColaboradorResponse): void {
    this.dependenteEmEdicao.set(dependente);
    this.dependenteForm.reset({
      nomeCompleto: dependente.nomeCompleto,
      cpf: formatCpf(dependente.cpf),
      dataNascimento: dependente.dataNascimento,
      grauParentesco: dependente.grauParentesco,
      incideIrrf: dependente.incideIrrf,
      elegivelSalarioFamilia: dependente.elegivelSalarioFamilia,
    });
    this.atualizarElegibilidadeDependente();
    this.dialogDependenteVisivel.set(true);
  }

  fecharDialogDependente(): void {
    if (!this.salvandoDependente()) {
      this.dialogDependenteVisivel.set(false);
    }
  }

  salvarDependente(): void {
    const colaborador = this.colaborador();
    if (!colaborador || this.salvandoDependente()) {
      return;
    }
    this.dependenteForm.markAllAsTouched();
    if (this.dependenteForm.invalid) {
      return;
    }
    const dependente = this.dependenteEmEdicao();
    const dados = this.dadosDependente();
    this.salvandoDependente.set(true);
    this.erro.set('');
    const requisicao = dependente
      ? this.colaboradoresApi.atualizarDependente(colaborador.id, dependente.id, dados)
      : this.colaboradoresApi.criarDependente(colaborador.id, dados);
    requisicao.pipe(take(1)).subscribe({
      next: (salvo) => {
        this.salvandoDependente.set(false);
        this.dialogDependenteVisivel.set(false);
        this.dependentes.update((atuais) => {
          const posicao = atuais.findIndex((item) => item.id === salvo.id);
          return posicao === -1
            ? [...atuais, salvo]
            : atuais.map((item) => (item.id === salvo.id ? salvo : item));
        });
      },
      error: (error: { status?: number; error?: { detail?: string } }) => {
        this.salvandoDependente.set(false);
        this.erro.set(this.mensagemDeErro(error, 'Não foi possível salvar o dependente.'));
      },
    });
  }

  solicitarInativacaoDependente(dependente: DependenteColaboradorResponse): void {
    this.confirmandoInativacao.set(dependente);
  }

  cancelarInativacaoDependente(): void {
    if (!this.salvandoDependente()) {
      this.confirmandoInativacao.set(null);
    }
  }

  confirmarInativacaoDependente(): void {
    const colaborador = this.colaborador();
    const dependente = this.confirmandoInativacao();
    if (!colaborador || !dependente || this.salvandoDependente()) {
      return;
    }
    this.salvandoDependente.set(true);
    this.erro.set('');
    this.colaboradoresApi
      .inativarDependente(colaborador.id, dependente.id)
      .pipe(take(1))
      .subscribe({
        next: () => {
          this.salvandoDependente.set(false);
          this.confirmandoInativacao.set(null);
          this.dependentes.update((atuais) => atuais.filter((item) => item.id !== dependente.id));
        },
        error: (error: { status?: number; error?: { detail?: string } }) => {
          this.salvandoDependente.set(false);
          this.erro.set(this.mensagemDeErro(error, 'Não foi possível remover o dependente.'));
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

  mascararCpf(cpf: string): string {
    const digitos = cpf.replace(/\D/g, '');
    return digitos.length === 11 ? `***.***.***-${digitos.slice(-2)}` : cpf;
  }

  camposContratoInvalidos(): string {
    const campos = Object.entries(this.contratoForm.controls)
      .filter(([, controle]) => controle.invalid)
      .map(([nome]) => this.rotulosContrato[nome] ?? nome);
    return campos.join(', ');
  }

  rotuloParentesco(parentesco: GrauParentesco): string {
    return this.parentescoOptions.find((opcao) => opcao.value === parentesco)?.label ?? parentesco;
  }

  rotuloMotivo(motivo: 'ADMISSAO' | MotivoAlteracaoContratual): string {
    if (motivo === 'ADMISSAO') {
      return 'Admissão';
    }
    return this.motivoOptions.find((opcao) => opcao.value === motivo)?.label ?? motivo;
  }

  camposAlterados(
    item: HistoricoCadastralColaboradorResponse,
  ): { rotulo: string; antes: string; depois: string }[] {
    const antes = lerSnapshot(item.dadosAnteriores);
    const depois = lerSnapshot(item.dadosNovos);
    return [...new Set([...Object.keys(antes), ...Object.keys(depois)])].map((campo) => ({
      rotulo: ROTULOS_CADASTRO[campo] ?? campo,
      antes: formatarValorCadastro(campo, antes[campo]),
      depois: formatarValorCadastro(campo, depois[campo]),
    }));
  }

  private carregarCatalogos(): void {
    forkJoin({
      cargos: this.admissaoApi.listarCargos(),
      departamentos: this.admissaoApi.listarDepartamentos(),
      jornadas: this.admissaoApi.listarJornadasTrabalho(),
    })
      .pipe(take(1))
      .subscribe({
        next: ({ cargos, departamentos, jornadas }) => {
          this.cargos.set(cargos.filter((cargo) => cargo.ativo));
          this.departamentos.set(departamentos);
          this.todasJornadas.set(jornadas);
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
      rg: colaborador.rg ?? '',
      emailPessoal: colaborador.emailPessoal ?? '',
      telefone: formatTelefone(colaborador.telefone ?? ''),
      cep: formatCep(colaborador.cep),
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

  private dadosDependente(): DependenteColaboradorRequest {
    const dados = this.dependenteForm.getRawValue();
    return {
      nomeCompleto: dados.nomeCompleto.trim(),
      cpf: dados.cpf.replace(/\D/g, ''),
      dataNascimento: dados.dataNascimento,
      grauParentesco: dados.grauParentesco as GrauParentesco,
      incideIrrf: dados.incideIrrf,
      elegivelSalarioFamilia: dados.elegivelSalarioFamilia,
    };
  }

  private atualizarElegibilidadeDependente(): void {
    const controle = this.dependenteForm.controls.elegivelSalarioFamilia;
    if (temAteQuatorzeAnos(this.dependenteForm.controls.dataNascimento.value)) {
      controle.enable({ emitEvent: false });
      return;
    }
    controle.setValue(false, { emitEvent: false });
    controle.disable({ emitEvent: false });
  }

  formatarTelefone(): void {
    const control = this.dadosPessoaisForm.controls.telefone;
    control.setValue(formatTelefone(control.value));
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
