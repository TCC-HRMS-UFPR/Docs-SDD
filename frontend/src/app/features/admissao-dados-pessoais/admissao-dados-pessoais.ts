import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { ReactiveFormsModule, Validators, NonNullableFormBuilder } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { debounceTime, distinctUntilChanged, take } from 'rxjs';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { InputTextModule } from 'primeng/inputtext';
import { InputMaskModule } from 'primeng/inputmask';
import { MessageModule } from 'primeng/message';
import { ProgressSpinnerModule } from 'primeng/progressspinner';
import { SelectModule } from 'primeng/select';
import {
  AdmissaoApiService,
  AtualizarDadosPessoaisAdmissaoRequest,
  CriarAdmissaoRequest,
  EstadoCivil,
  Sexo,
} from '../../core/services/admissao-api.service';
import { ViaCepService } from '../../core/services/viacep.service';
import {
  cpfValidator,
  textoObrigatorio,
  UF_PATTERN,
  TELEFONE_PATTERN,
  formatTelefone,
  digitsOnly,
  formatCep,
  formatCpf,
  pastDateValidator,
} from '../../core/forms/input.validators';
import { SidebarComponent } from '../../layout/sidebar/sidebar';

type EstadoCpf = 'inicial' | 'consultando' | 'disponivel' | 'cadastrado';
type EstadoCep = 'inicial' | 'consultando' | 'encontrado' | 'manual';

const CAMPOS_ENDERECO_AUTOMATICO = ['logradouro', 'bairro', 'cidade', 'uf'] as const;

interface Opcao<T extends string> {
  label: string;
  value: T;
}

@Component({
  selector: 'app-admissao-dados-pessoais',
  imports: [
    ReactiveFormsModule,
    ButtonModule,
    DialogModule,
    InputTextModule,
    InputMaskModule,
    MessageModule,
    ProgressSpinnerModule,
    SelectModule,
    SidebarComponent,
  ],
  templateUrl: './admissao-dados-pessoais.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdmissaoDadosPessoaisComponent {
  private readonly formBuilder = inject(NonNullableFormBuilder);
  private readonly admissaoApi = inject(AdmissaoApiService);
  private readonly viaCep = inject(ViaCepService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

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

  readonly ufOptions: Opcao<string>[] = [
    'AC',
    'AL',
    'AP',
    'AM',
    'BA',
    'CE',
    'DF',
    'ES',
    'GO',
    'MA',
    'MT',
    'MS',
    'MG',
    'PA',
    'PB',
    'PR',
    'PE',
    'PI',
    'RJ',
    'RN',
    'RS',
    'RO',
    'RR',
    'SC',
    'SP',
    'SE',
    'TO',
  ].map((uf) => ({ label: uf, value: uf }));

  readonly form = this.formBuilder.group({
    nomeCompleto: this.formBuilder.control('', [textoObrigatorio, Validators.maxLength(150)]),
    cpf: this.formBuilder.control('', [Validators.required, cpfValidator()]),
    dataNascimento: this.formBuilder.control('', [Validators.required, pastDateValidator()]),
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

  readonly estadoCpf = signal<EstadoCpf>('inicial');
  readonly estadoCep = signal<EstadoCep>('inicial');
  readonly salvando = signal(false);
  readonly cancelando = signal(false);
  readonly cancelarVisivel = signal(false);
  readonly erroEnvio = signal('');
  readonly mensagemCep = signal('');
  readonly admissaoCriada = signal<number | null>(null);
  readonly admissaoExistente = signal(false);
  readonly carregandoAdmissao = signal(false);

  constructor() {
    this.form.controls.cpf.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => {
      this.estadoCpf.set('inicial');
      this.clearCpfCadastradoError();
    });

    this.form.controls.cep.valueChanges
      .pipe(debounceTime(250), distinctUntilChanged(), takeUntilDestroyed(this.destroyRef))
      .subscribe((value) => {
        this.habilitarCamposEnderecoAutomatico();
        this.consultarCep(digitsOnly(value));
      });

    const admissaoId = this.idDaRota();
    if (admissaoId !== null) {
      this.carregarAdmissaoPersistida(admissaoId);
    }
  }

  formatarTelefone(): void {
    const control = this.form.controls.telefone;
    control.setValue(formatTelefone(control.value));
  }

  campoInvalido(campo: keyof typeof this.form.controls): boolean {
    const control = this.form.controls[campo];
    return control.invalid && (control.touched || control.dirty);
  }

  podeAvancarParaDependentes(): boolean {
    if (!this.admissaoExistente() && this.admissaoCriada() !== null) {
      return false;
    }
    const cpfDisponivel = this.admissaoExistente() || this.estadoCpf() === 'disponivel';
    return this.form.valid && cpfDisponivel && !this.salvando() && !this.carregandoAdmissao();
  }

  verificarCpf(): void {
    const cpf = this.form.controls.cpf;
    cpf.markAsTouched();

    if (cpf.invalid) {
      return;
    }

    const cpfConsultado = digitsOnly(cpf.value);
    this.estadoCpf.set('consultando');
    this.admissaoApi
      .verificarDisponibilidadeCpf(cpfConsultado)
      .pipe(take(1))
      .subscribe({
        next: ({ disponivel }) => {
          if (digitsOnly(this.form.controls.cpf.value) !== cpfConsultado) {
            return;
          }

          if (disponivel) {
            this.clearCpfCadastradoError();
            this.estadoCpf.set('disponivel');
            return;
          }

          cpf.setErrors({ ...cpf.errors, cpfCadastrado: true });
          this.estadoCpf.set('cadastrado');
        },
        error: () => {
          if (digitsOnly(this.form.controls.cpf.value) !== cpfConsultado) {
            return;
          }
          this.estadoCpf.set('inicial');
        },
      });
  }

  abrirCancelamento(): void {
    if (this.salvando() || this.cancelando()) {
      return;
    }

    this.cancelarVisivel.set(true);
  }

  confirmarCancelamento(): void {
    if (this.salvando() || this.cancelando()) {
      return;
    }

    this.erroEnvio.set('');
    const admissaoId = this.admissaoCriada();

    if (admissaoId === null) {
      this.finalizarCancelamentoLocal();
      return;
    }

    this.cancelando.set(true);
    this.admissaoApi
      .cancelar(admissaoId)
      .pipe(take(1))
      .subscribe({
        next: () => {
          this.cancelando.set(false);
          this.finalizarCancelamentoLocal();
        },
        error: () => {
          this.cancelando.set(false);
          this.erroEnvio.set('Não foi possível cancelar a admissão. Tente novamente.');
        },
      });
  }

  private finalizarCancelamentoLocal(): void {
    this.form.reset();
    this.admissaoCriada.set(null);
    this.cancelarVisivel.set(false);
    this.router.navigate(['/rh/admissoes']);
  }

  enviar(): void {
    this.erroEnvio.set('');
    const admissaoExistente = this.admissaoCriada();
    if (this.admissaoExistente() && admissaoExistente !== null) {
      this.form.markAllAsTouched();
      if (!this.podeAvancarParaDependentes()) {
        return;
      }
      this.salvando.set(true);
      this.admissaoApi
        .atualizarDadosPessoais(admissaoExistente, this.atualizarDadosPessoaisRequest())
        .pipe(take(1))
        .subscribe({
          next: () => {
            this.salvando.set(false);
            this.router.navigate(['/rh/admissoes', admissaoExistente, 'dependentes']);
          },
          error: (error: { status?: number; error?: { detail?: string } }) => {
            this.salvando.set(false);
            this.erroEnvio.set(
              error.status === 401 || error.status === 403
                ? 'Sua sessão não tem permissão para alterar esta admissão.'
                : (error.error?.detail ?? 'Não foi possível atualizar os dados. Tente novamente.'),
            );
          },
        });
      return;
    }

    this.form.markAllAsTouched();

    if (!this.podeAvancarParaDependentes()) {
      return;
    }

    this.salvando.set(true);
    this.admissaoApi
      .criar(this.criarRequest())
      .pipe(take(1))
      .subscribe({
        next: ({ id }) => {
          this.salvando.set(false);
          this.admissaoCriada.set(id);
          this.router.navigate(['/rh/admissoes', id, 'dependentes']);
        },
        error: (error: { status?: number; error?: { title?: string; detail?: string } }) => {
          this.salvando.set(false);

          if (error.status === 409 && error.error?.title === 'E-mail pessoal já cadastrado') {
            this.form.controls.emailPessoal.setErrors({
              ...this.form.controls.emailPessoal.errors,
              emailPessoalJaCadastrado: true,
            });
            this.erroEnvio.set('Este e-mail pessoal já está cadastrado no sistema.');
            return;
          }

          if (error.status === 409) {
            this.form.controls.cpf.setErrors({
              ...this.form.controls.cpf.errors,
              cpfCadastrado: true,
            });
            this.estadoCpf.set('cadastrado');
            return;
          }

          this.erroEnvio.set(
            error.status === 401 || error.status === 403
              ? 'Sua sessão não tem permissão para iniciar uma admissão.'
              : (error.error?.detail ?? 'Não foi possível salvar os dados. Tente novamente.'),
          );
        },
      });
  }

  private consultarCep(cep: string): void {
    if (cep.length !== 8) {
      this.estadoCep.set('inicial');
      this.mensagemCep.set('');
      return;
    }

    this.estadoCep.set('consultando');
    this.mensagemCep.set('');
    this.viaCep
      .buscar(cep)
      .pipe(take(1))
      .subscribe({
        next: (endereco) => {
          if (digitsOnly(this.form.controls.cep.value) !== cep) {
            return;
          }

          if (
            !endereco ||
            !endereco.logradouro ||
            !endereco.bairro ||
            !endereco.cidade ||
            !endereco.uf
          ) {
            this.form.patchValue({
              ...(endereco?.logradouro ? { logradouro: endereco.logradouro } : {}),
              ...(endereco?.bairro ? { bairro: endereco.bairro } : {}),
              ...(endereco?.cidade ? { cidade: endereco.cidade } : {}),
              ...(endereco?.uf ? { uf: endereco.uf } : {}),
            });
            this.estadoCep.set('manual');
            this.mensagemCep.set(
              'CEP não possui endereço completo. Preencha os campos restantes manualmente.',
            );
            return;
          }

          this.form.patchValue({
            ...(endereco.logradouro ? { logradouro: endereco.logradouro } : {}),
            ...(endereco.bairro ? { bairro: endereco.bairro } : {}),
            cidade: endereco.cidade,
            uf: endereco.uf,
          });
          this.desabilitarCamposEnderecoAutomatico();
          this.estadoCep.set('encontrado');
          this.mensagemCep.set(
            'Endereço preenchido pelo CEP. Altere o CEP para consultar outro endereço.',
          );
        },
        error: (error: { name?: string }) => {
          this.estadoCep.set('manual');
          this.mensagemCep.set(
            error.name === 'TimeoutError'
              ? 'A consulta de CEP demorou demais. Preencha o endereço manualmente.'
              : 'Não foi possível consultar o CEP agora. Preencha o endereço manualmente.',
          );
        },
      });
  }

  private carregarAdmissaoPersistida(admissaoId: number): void {
    this.carregandoAdmissao.set(true);
    this.admissaoApi
      .buscar(admissaoId)
      .pipe(take(1))
      .subscribe({
        next: (admissao) => {
          this.carregandoAdmissao.set(false);
          if (admissao.status !== 'ADMISSAO_EM_ANDAMENTO') {
            this.erroEnvio.set('Esta admissão não está disponível para alteração.');
            return;
          }

          this.form.patchValue(
            {
              nomeCompleto: admissao.nomeCompleto,
              cpf: formatCpf(admissao.cpf),
              dataNascimento: admissao.dataNascimento,
              sexo: admissao.sexo,
              estadoCivil: admissao.estadoCivil,
              rg: admissao.rg ?? '',
              emailPessoal: admissao.emailPessoal ?? '',
              telefone: formatTelefone(admissao.telefone ?? ''),
              cep: formatCep(admissao.cep),
              logradouro: admissao.logradouro,
              numero: admissao.numero,
              complemento: admissao.complemento ?? '',
              bairro: admissao.bairro,
              cidade: admissao.cidade,
              uf: admissao.uf,
            },
            { emitEvent: false },
          );
          if (admissao.contrato) {
            const dataAdmissao = admissao.contrato.dataAdmissao;
            this.form.controls.dataNascimento.addValidators((control) =>
              control.value && control.value >= dataAdmissao ? { dataInvalida: true } : null,
            );
            this.form.controls.dataNascimento.updateValueAndValidity({ emitEvent: false });
          }
          this.form.controls.cpf.disable({ emitEvent: false });
          this.admissaoCriada.set(admissao.id);
          this.admissaoExistente.set(true);
        },
        error: (error: { status?: number; error?: { detail?: string } }) => {
          this.carregandoAdmissao.set(false);
          this.erroEnvio.set(
            error.status === 401 || error.status === 403
              ? 'Sua sessão não tem permissão para consultar esta admissão.'
              : (error.error?.detail ?? 'Não foi possível carregar a admissão.'),
          );
        },
      });
  }

  private idDaRota(): number | null {
    const value = Number(this.route.snapshot.paramMap.get('id'));
    return Number.isSafeInteger(value) && value > 0 ? value : null;
  }

  private criarRequest(): CriarAdmissaoRequest {
    const dados = this.form.getRawValue();

    return {
      nomeCompleto: dados.nomeCompleto.trim(),
      cpf: digitsOnly(dados.cpf),
      dataNascimento: dados.dataNascimento,
      sexo: dados.sexo as Sexo,
      estadoCivil: dados.estadoCivil as EstadoCivil,
      cep: digitsOnly(dados.cep),
      logradouro: dados.logradouro.trim(),
      numero: dados.numero.trim(),
      complemento: dados.complemento.trim() || null,
      bairro: dados.bairro.trim(),
      cidade: dados.cidade.trim(),
      uf: dados.uf,
      rg: dados.rg.trim() || null,
      emailPessoal: dados.emailPessoal.trim(),
      telefone: dados.telefone.trim() || null,
    };
  }

  private atualizarDadosPessoaisRequest(): AtualizarDadosPessoaisAdmissaoRequest {
    const { cpf: _cpf, ...dados } = this.criarRequest();
    return dados;
  }

  private habilitarCamposEnderecoAutomatico(): void {
    CAMPOS_ENDERECO_AUTOMATICO.forEach((campo) =>
      this.form.controls[campo].enable({ emitEvent: false }),
    );
  }

  private desabilitarCamposEnderecoAutomatico(): void {
    CAMPOS_ENDERECO_AUTOMATICO.forEach((campo) =>
      this.form.controls[campo].disable({ emitEvent: false }),
    );
  }

  private clearCpfCadastradoError(): void {
    const errors = this.form.controls.cpf.errors;

    if (!errors?.['cpfCadastrado']) {
      return;
    }

    const { cpfCadastrado, ...remaining } = errors;
    this.form.controls.cpf.setErrors(Object.keys(remaining).length ? remaining : null);
  }
}
