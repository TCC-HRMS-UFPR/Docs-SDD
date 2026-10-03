import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormArray, NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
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
} from '../admissao-dados-pessoais/admissao-dados-pessoais.validators';

interface Opcao<T extends string> {
  label: string;
  value: T;
}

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
    dependentes: this.formBuilder.array([]),
  });
  readonly carregando = signal(true);
  readonly salvando = signal(false);
  readonly erro = signal('');
  readonly admissao = signal<AdmissaoDetalheResponse | null>(null);

  constructor() {
    this.carregar();
  }

  get dependentes(): FormArray {
    return this.form.controls.dependentes;
  }

  adicionarDependente(dados?: DependenteAdmissaoRequest): void {
    this.dependentes.push(
      this.formBuilder.group({
        nomeCompleto: this.formBuilder.control(dados?.nomeCompleto ?? '', [
          Validators.required,
          Validators.maxLength(150),
        ]),
        cpf: this.formBuilder.control(dados ? formatCpf(dados.cpf) : '', [
          Validators.required,
          cpfValidator(),
        ]),
        dataNascimento: this.formBuilder.control(dados?.dataNascimento ?? '', Validators.required),
        grauParentesco: this.formBuilder.control<GrauParentesco | ''>(
          dados?.grauParentesco ?? '',
          Validators.required,
        ),
        incideIrrf: this.formBuilder.control(dados?.incideIrrf ?? false),
        elegivelSalarioFamilia: this.formBuilder.control(dados?.elegivelSalarioFamilia ?? false),
      }),
    );
  }

  removerDependente(index: number): void {
    if (this.salvando()) {
      return;
    }
    this.dependentes.removeAt(index);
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
