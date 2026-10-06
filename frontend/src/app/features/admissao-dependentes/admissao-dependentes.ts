import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import {
  FormArray,
  FormControl,
  FormGroup,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { take } from 'rxjs';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { MessageModule } from 'primeng/message';
import { ProgressSpinnerModule } from 'primeng/progressspinner';
import { SelectModule } from 'primeng/select';

import {
  AdmissaoApiService,
  AdmissaoDetalheResponse,
  DependenteAdmissaoRequest,
  GrauParentesco,
} from '../../core/services/admissao-api.service';
import { SidebarComponent } from '../../layout/sidebar/sidebar';
import {
  cpfValidator,
  digitsOnly,
  formatCpf,
  pastDateValidator,
} from '../admissao-dados-pessoais/admissao-dados-pessoais.validators';

interface Opcao<T extends string> {
  label: string;
  value: T;
}

type DependenteForm = FormGroup<{
  nomeCompleto: FormControl<string>;
  cpf: FormControl<string>;
  dataNascimento: FormControl<string>;
  grauParentesco: FormControl<GrauParentesco | ''>;
  incideIrrf: FormControl<boolean>;
  elegivelSalarioFamilia: FormControl<boolean>;
}>;

@Component({
  selector: 'app-admissao-dependentes',
  imports: [
    ReactiveFormsModule,
    ButtonModule,
    InputTextModule,
    MessageModule,
    ProgressSpinnerModule,
    SelectModule,
    SidebarComponent,
  ],
  templateUrl: './admissao-dependentes.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdmissaoDependentesComponent {
  private readonly formBuilder = inject(NonNullableFormBuilder);
  private readonly admissaoApi = inject(AdmissaoApiService);
  private readonly router = inject(Router);

  readonly admissaoId = inject(ActivatedRoute).snapshot.paramMap.get('id');
  readonly parentescoOptions: Opcao<GrauParentesco>[] = [
    { label: 'Cônjuge', value: 'CONJUGE' },
    { label: 'Filho(a)', value: 'FILHO_A' },
    { label: 'Enteado(a)', value: 'ENTEADO_A' },
    { label: 'Pai ou mãe', value: 'PAI_MAE' },
    { label: 'Outro', value: 'OUTRO' },
  ];

  readonly form = this.formBuilder.group({
    dependentes: this.formBuilder.array<DependenteForm>([]),
  });
  readonly carregando = signal(true);
  readonly salvando = signal(false);
  readonly erro = signal('');
  readonly admissao = signal<AdmissaoDetalheResponse | null>(null);
  readonly possuiDependentes = signal(false);

  constructor() {
    this.carregar();
  }

  get dependentes(): FormArray<DependenteForm> {
    return this.form.controls.dependentes;
  }

  adicionarDependente(dados?: DependenteAdmissaoRequest): void {
    this.possuiDependentes.set(true);
    const grupo: DependenteForm = this.formBuilder.group({
      nomeCompleto: this.formBuilder.control(dados?.nomeCompleto ?? '', [
        Validators.required,
        Validators.maxLength(150),
      ]),
      cpf: this.formBuilder.control(dados ? formatCpf(dados.cpf) : '', [
        Validators.required,
        cpfValidator(),
      ]),
      dataNascimento: this.formBuilder.control(dados?.dataNascimento ?? '', [
        Validators.required,
        pastDateValidator(),
      ]),
      grauParentesco: this.formBuilder.control<GrauParentesco | ''>(
        dados?.grauParentesco ?? '',
        Validators.required,
      ),
      incideIrrf: this.formBuilder.control(dados?.incideIrrf ?? false),
      elegivelSalarioFamilia: this.formBuilder.control(dados?.elegivelSalarioFamilia ?? false),
    });
    grupo.controls.dataNascimento.valueChanges.subscribe(() => this.atualizarElegibilidade(grupo));
    grupo.controls.cpf.valueChanges.subscribe(() => this.atualizarDuplicidadeDeCpf());
    this.atualizarElegibilidade(grupo);
    this.dependentes.push(grupo);
  }

  removerDependente(index: number): void {
    if (this.salvando()) {
      return;
    }
    this.dependentes.removeAt(index);
    this.atualizarDuplicidadeDeCpf();
  }

  definirPossuiDependentes(possuiDependentes: boolean): void {
    if (this.salvando()) {
      return;
    }
    this.possuiDependentes.set(possuiDependentes);
    if (!possuiDependentes) {
      this.dependentes.clear();
    }
  }

  elegivelSalarioFamiliaPermitido(index: number): boolean {
    const dataNascimento = this.dependentes.at(index).get('dataNascimento')?.value as string;
    return this.temAteQuatorzeAnos(dataNascimento);
  }

  formatarCpf(index: number): void {
    const control = this.dependentes.at(index).get('cpf');
    if (!control) {
      return;
    }
    const formatted = formatCpf(control.value as string);
    if (formatted !== control.value) {
      control.setValue(formatted, { emitEvent: false });
    }
  }

  campoInvalido(index: number, campo: string): boolean {
    const control = this.dependentes.at(index).get(campo);
    return Boolean(control?.invalid && (control.touched || control.dirty));
  }

  salvar(): void {
    const admissaoId = this.idNumerico();
    if (admissaoId === null || this.salvando()) {
      return;
    }

    this.erro.set('');
    if (this.possuiDependentes() && this.dependentes.length === 0) {
      this.erro.set('Adicione ao menos um dependente ou informe que não há dependentes.');
      return;
    }
    this.form.markAllAsTouched();
    if (this.form.invalid) {
      return;
    }

    this.salvando.set(true);
    this.admissaoApi
      .atualizarDependentes(admissaoId, { dependentes: this.dependentesRequest() })
      .pipe(take(1))
      .subscribe({
        next: () => {
          this.salvando.set(false);
          this.router.navigate(['/rh/admissoes', admissaoId, 'documentos']);
        },
        error: (error: { status?: number; error?: { detail?: string } }) => {
          this.salvando.set(false);
          this.erro.set(
            this.mensagemDeErro(error, 'Não foi possível salvar os dependentes. Tente novamente.'),
          );
        },
      });
  }

  voltarParaDadosPessoais(): void {
    const admissaoId = this.idNumerico();
    if (admissaoId !== null && !this.salvando()) {
      this.router.navigate(['/rh/admissoes', admissaoId, 'dados-pessoais']);
    }
  }

  private carregar(): void {
    const admissaoId = this.idNumerico();
    if (admissaoId === null) {
      this.carregando.set(false);
      this.erro.set('Identificador de admissão inválido.');
      return;
    }

    this.admissaoApi
      .buscar(admissaoId)
      .pipe(take(1))
      .subscribe({
        next: (admissao) => {
          this.carregando.set(false);
          this.admissao.set(admissao);
          if (admissao.status !== 'ADMISSAO_EM_ANDAMENTO') {
            this.erro.set('Esta admissão não está disponível para alteração.');
            return;
          }
          this.possuiDependentes.set(admissao.dependentes.length > 0);
          admissao.dependentes.forEach((dependente) => this.adicionarDependente(dependente));
        },
        error: (error: { status?: number; error?: { detail?: string } }) => {
          this.carregando.set(false);
          this.erro.set(this.mensagemDeErro(error, 'Não foi possível carregar a admissão.'));
        },
      });
  }

  private dependentesRequest(): DependenteAdmissaoRequest[] {
    return this.dependentes.getRawValue().map((dependente) => ({
      nomeCompleto: dependente.nomeCompleto.trim(),
      cpf: digitsOnly(dependente.cpf),
      dataNascimento: dependente.dataNascimento,
      grauParentesco: dependente.grauParentesco as GrauParentesco,
      incideIrrf: dependente.incideIrrf,
      elegivelSalarioFamilia: dependente.elegivelSalarioFamilia,
    }));
  }

  private atualizarElegibilidade(grupo: DependenteForm): void {
    const campoElegibilidade = grupo.get('elegivelSalarioFamilia');
    const dataNascimento = grupo.get('dataNascimento')?.value as string;
    if (this.temAteQuatorzeAnos(dataNascimento)) {
      campoElegibilidade?.enable({ emitEvent: false });
      return;
    }
    campoElegibilidade?.setValue(false, { emitEvent: false });
    campoElegibilidade?.disable({ emitEvent: false });
  }

  private atualizarDuplicidadeDeCpf(): void {
    const gruposPorCpf = new Map<string, DependenteForm[]>();
    this.dependentes.controls.forEach((grupo) => {
      const cpf = digitsOnly(grupo.controls['cpf'].value as string);
      const errors = grupo.controls['cpf'].errors;
      if (errors?.['cpfDuplicado']) {
        const { cpfDuplicado, ...restantes } = errors;
        grupo.controls['cpf'].setErrors(Object.keys(restantes).length ? restantes : null, {
          emitEvent: false,
        });
      }
      if (cpf.length === 11) {
        gruposPorCpf.set(cpf, [...(gruposPorCpf.get(cpf) ?? []), grupo]);
      }
    });

    gruposPorCpf.forEach((grupos) => {
      if (grupos.length > 1) {
        grupos.forEach((grupo) => {
          grupo.controls['cpf'].setErrors(
            {
              ...grupo.controls['cpf'].errors,
              cpfDuplicado: true,
            },
            { emitEvent: false },
          );
        });
      }
    });
  }

  private temAteQuatorzeAnos(dataNascimento: string): boolean {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(dataNascimento)) {
      return false;
    }
    const nascimento = new Date(`${dataNascimento}T00:00:00`);
    const hoje = new Date();
    const inicioDeHoje = new Date(hoje.getFullYear(), hoje.getMonth(), hoje.getDate());
    if (Number.isNaN(nascimento.getTime()) || nascimento >= inicioDeHoje) {
      return false;
    }
    let idade = hoje.getFullYear() - nascimento.getFullYear();
    const aniversarioAindaNaoOcorreu =
      hoje.getMonth() < nascimento.getMonth() ||
      (hoje.getMonth() === nascimento.getMonth() && hoje.getDate() < nascimento.getDate());
    if (aniversarioAindaNaoOcorreu) {
      idade -= 1;
    }
    return idade >= 0 && idade <= 14;
  }

  private idNumerico(): number | null {
    const value = Number(this.admissaoId);
    return Number.isSafeInteger(value) && value > 0 ? value : null;
  }

  private mensagemDeErro(
    error: { status?: number; error?: { detail?: string } },
    fallback: string,
  ): string {
    if (error.status === 401 || error.status === 403) {
      return 'Sua sessão não tem permissão para alterar esta admissão.';
    }
    return error.error?.detail ?? fallback;
  }
}
