import {
  ChangeDetectionStrategy,
  Component,
  computed,
  effect,
  inject,
  input,
  output,
  signal,
  untracked,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  NonNullableFormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn,
  Validators,
} from '@angular/forms';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { InputTextModule } from 'primeng/inputtext';
import { SelectModule } from 'primeng/select';
import {
  ConfiguracaoDepartamentoCrud,
  Departamento,
  DepartamentoFormValue,
  DepartamentoPaiOpcao,
  EstabelecimentoOpcao,
  GestorOpcao,
} from '../../departamentos.models';

const textoObrigatorio: ValidatorFn = (control): ValidationErrors | null =>
  typeof control.value === 'string' && control.value.trim() ? null : { required: true };

@Component({
  selector: 'app-departamento-form',
  standalone: true,
  imports: [ReactiveFormsModule, ButtonModule, DialogModule, InputTextModule, SelectModule],
  templateUrl: './departamento-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DepartamentoFormComponent {
  readonly visivel = input(false);
  readonly salvando = input(false);
  readonly config = input.required<ConfiguracaoDepartamentoCrud>();
  readonly departamento = input<Departamento | null>(null);
  readonly opcoesEstabelecimentos = input.required<EstabelecimentoOpcao[]>();
  readonly opcoesGestores = input.required<GestorOpcao[]>();
  readonly opcoesPai = input<DepartamentoPaiOpcao[]>([]);

  readonly salvar = output<DepartamentoFormValue>();
  readonly cancelar = output<void>();

  private readonly fb = inject(NonNullableFormBuilder);
  private readonly estabelecimentoSelecionado = signal<number | null>(null);

  readonly form = this.fb.group({
    nomeDepartamento: this.fb.control('', [textoObrigatorio, Validators.maxLength(150)]),
    centroCusto: this.fb.control('', textoObrigatorio),
    estabelecimentoId: this.fb.control<number | null>(null, Validators.required),
    departamentoPaiId: this.fb.control<number | null>(null),
    gestorResponsavelId: this.fb.control<number | null>(null),
  });

  readonly opcoesPaiFiltradas = computed(() => {
    const estabelecimentoId = this.estabelecimentoSelecionado();
    return estabelecimentoId === null
      ? []
      : this.opcoesPai().filter((opcao) => opcao.estabelecimentoId === estabelecimentoId);
  });

  constructor() {
    this.form.controls.estabelecimentoId.valueChanges
      .pipe(takeUntilDestroyed())
      .subscribe((estabelecimentoId) => {
        this.estabelecimentoSelecionado.set(estabelecimentoId);
        const paiAtual = this.form.controls.departamentoPaiId.value;
        if (
          paiAtual !== null &&
          !this.opcoesPai().some(
            (opcao) => opcao.id === paiAtual && opcao.estabelecimentoId === estabelecimentoId,
          )
        ) {
          this.form.controls.departamentoPaiId.setValue(null);
        }
      });

    effect(() => {
      const visivel = this.visivel();
      const departamento = this.departamento();

      if (visivel) {
        untracked(() => this.prepararFormulario(departamento));
      }
    });
  }

  get tituloDialogo(): string {
    return this.departamento()
      ? `Editar ${this.config().rotuloEntidade}`
      : this.config().rotuloNovo;
  }

  campoInvalido(campo: keyof typeof this.form.controls): boolean {
    const control = this.form.controls[campo];
    return control.invalid && (control.touched || control.dirty);
  }

  aoSalvar(): void {
    this.form.markAllAsTouched();

    if (this.form.invalid || this.salvando()) {
      return;
    }

    const value = this.form.getRawValue();
    this.salvar.emit({
      nomeDepartamento: value.nomeDepartamento.trim(),
      centroCusto: value.centroCusto.trim(),
      estabelecimentoId: value.estabelecimentoId,
      departamentoPaiId: value.departamentoPaiId,
      gestorResponsavelId: value.gestorResponsavelId,
    });
  }

  aoCancelar(): void {
    this.cancelar.emit();
  }

  private prepararFormulario(departamento: Departamento | null): void {
    this.form.reset();

    const controlePai = this.form.controls.departamentoPaiId;
    if (this.config().paiObrigatorio) {
      controlePai.addValidators(Validators.required);
    } else {
      controlePai.clearValidators();
    }
    controlePai.updateValueAndValidity();

    if (departamento) {
      this.form.patchValue(departamento);
    }
  }
}
