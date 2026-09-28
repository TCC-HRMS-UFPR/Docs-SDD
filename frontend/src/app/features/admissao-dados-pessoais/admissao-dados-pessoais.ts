import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { ReactiveFormsModule, Validators, NonNullableFormBuilder } from '@angular/forms';
import { Router } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { debounceTime, distinctUntilChanged, take } from 'rxjs';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { InputTextModule } from 'primeng/inputtext';
import { MessageModule } from 'primeng/message';
import { ProgressSpinnerModule } from 'primeng/progressspinner';
import { SelectModule } from 'primeng/select';
import {
  AdmissaoApiService,
  CriarAdmissaoRequest,
  EstadoCivil,
  Sexo,
} from '../../core/services/admissao-api.service';
import { ViaCepService } from '../../core/services/viacep.service';
import {
  cpfValidator,
  digitsOnly,
  formatCep,
  formatCpf,
  pastDateValidator,
} from './admissao-dados-pessoais.validators';
import { SidebarComponent } from '../../layout/sidebar/sidebar';

type EstadoCpf = 'inicial' | 'consultando' | 'disponivel' | 'cadastrado';
type EstadoCep = 'inicial' | 'consultando' | 'encontrado' | 'manual';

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
    nomeCompleto: this.formBuilder.control('', [Validators.required, Validators.maxLength(150)]),
    cpf: this.formBuilder.control('', [Validators.required, cpfValidator()]),
    dataNascimento: this.formBuilder.control('', [Validators.required, pastDateValidator()]),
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

  readonly estadoCpf = signal<EstadoCpf>('inicial');
  readonly estadoCep = signal<EstadoCep>('inicial');
  readonly salvando = signal(false);
  readonly cancelando = signal(false);
  readonly cancelarVisivel = signal(false);
  readonly erroEnvio = signal('');
  readonly admissaoCriada = signal<number | null>(null);

  constructor() {
    this.form.controls.cpf.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((value) => {
        const formatted = formatCpf(value);

        if (value !== formatted) {
          this.form.controls.cpf.setValue(formatted, { emitEvent: false });
        }

        this.estadoCpf.set('inicial');
        this.clearCpfCadastradoError();
      });

    this.form.controls.cep.valueChanges
      .pipe(debounceTime(250), distinctUntilChanged(), takeUntilDestroyed(this.destroyRef))
      .subscribe((value) => {
        const formatted = formatCep(value);

        if (value !== formatted) {
          this.form.controls.cep.setValue(formatted, { emitEvent: false });
        }

        this.consultarCep(digitsOnly(formatted));
      });
  }

  campoInvalido(campo: keyof typeof this.form.controls): boolean {
    const control = this.form.controls[campo];
    return control.invalid && (control.touched || control.dirty);
  }

  podeAvancarParaDependentes(): boolean {
    return (
      this.form.valid &&
      this.estadoCpf() === 'disponivel' &&
      !this.salvando() &&
      this.admissaoCriada() === null
    );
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
    this.liberarEndereco();
    this.admissaoCriada.set(null);
    this.cancelarVisivel.set(false);
    this.router.navigate(['/dashboard']);
  }

  enviar(): void {
    this.erroEnvio.set('');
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
        error: (error: { status?: number; error?: { detail?: string } }) => {
          this.salvando.set(false);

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
      this.liberarEndereco();
      return;
    }

    this.estadoCep.set('consultando');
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
            this.estadoCep.set('manual');
            this.liberarEndereco();
            return;
          }

          this.form.patchValue(endereco);
          this.bloquearEndereco();
          this.estadoCep.set('encontrado');
        },
        error: () => {
          this.estadoCep.set('manual');
          this.liberarEndereco();
        },
      });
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
    };
  }

  private bloquearEndereco(): void {
    this.form.controls.logradouro.disable({ emitEvent: false });
    this.form.controls.bairro.disable({ emitEvent: false });
    this.form.controls.cidade.disable({ emitEvent: false });
    this.form.controls.uf.disable({ emitEvent: false });
  }

  private liberarEndereco(): void {
    this.form.controls.logradouro.enable({ emitEvent: false });
    this.form.controls.bairro.enable({ emitEvent: false });
    this.form.controls.cidade.enable({ emitEvent: false });
    this.form.controls.uf.enable({ emitEvent: false });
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
