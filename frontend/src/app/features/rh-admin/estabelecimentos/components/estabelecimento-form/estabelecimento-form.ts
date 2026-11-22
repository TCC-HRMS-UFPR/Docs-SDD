import { cnpjValidator, normalizarCnpj } from '../../../../../core/forms/cnpj';
import { textoObrigatorio } from '../../../../../core/forms/input.validators';
import {
  ChangeDetectionStrategy,
  Component,
  effect,
  inject,
  input,
  output,
  untracked,
} from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { InputTextModule } from 'primeng/inputtext';
import { MessageModule } from 'primeng/message';
import { SelectModule } from 'primeng/select';
import {
  EmpresaOpcao,
  Estabelecimento,
  EstabelecimentoFormValue,
} from '../../estabelecimentos.models';

@Component({
  selector: 'app-estabelecimento-form',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    ButtonModule,
    DialogModule,
    InputTextModule,
    MessageModule,
    SelectModule,
  ],
  templateUrl: './estabelecimento-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EstabelecimentoFormComponent {
  readonly visivel = input(false);
  readonly salvando = input(false);
  readonly erro = input('');
  readonly estabelecimento = input<Estabelecimento | null>(null);
  readonly empresas = input.required<EmpresaOpcao[]>();

  readonly salvar = output<EstabelecimentoFormValue>();
  readonly cancelar = output<void>();

  private readonly fb = inject(NonNullableFormBuilder);

  readonly form = this.fb.group({
    nomeEstabelecimento: this.fb.control('', [textoObrigatorio, Validators.maxLength(150)]),
    cnpj: this.fb.control('', [Validators.required, cnpjValidator()]),
    empresaId: this.fb.control<number | null>(null, Validators.required),
  });

  constructor() {
    effect(() => {
      const visivel = this.visivel();
      const estabelecimento = this.estabelecimento();
      if (visivel) {
        untracked(() => {
          this.form.reset();
          if (estabelecimento) {
            this.form.patchValue(estabelecimento);
          }
        });
      }
    });
  }

  get tituloDialogo(): string {
    return this.estabelecimento() ? 'Editar Estabelecimento' : 'Novo Estabelecimento';
  }

  campoInvalido(campo: keyof typeof this.form.controls): boolean {
    const control = this.form.controls[campo];
    return control.invalid && (control.touched || control.dirty);
  }

  aoDigitarCnpj(event: Event): void {
    const input = event.target as HTMLInputElement;
    const cnpj = normalizarCnpj(input.value);
    input.value = cnpj;
    this.form.controls.cnpj.setValue(cnpj);
  }

  aoSalvar(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.salvando()) {
      return;
    }

    const value = this.form.getRawValue();
    this.salvar.emit({
      nomeEstabelecimento: value.nomeEstabelecimento.trim(),
      cnpj: value.cnpj,
      empresaId: value.empresaId,
    });
  }
}
