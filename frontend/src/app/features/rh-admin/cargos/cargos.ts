import { textoObrigatorio, decimalValidator } from '../../../core/forms/input.validators';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn,
  Validators,
} from '@angular/forms';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { InputTextModule } from 'primeng/inputtext';
import { InputNumberModule } from 'primeng/inputnumber';
import { MessageModule } from 'primeng/message';
import { TableModule } from 'primeng/table';
import { finalize } from 'rxjs';
import { Cargo, CargoFormValue, formatarValorMonetario } from './cargos.models';
import { CargoService } from './cargos.service';

const faixaSalarialValida: ValidatorFn = (control): ValidationErrors | null => {
  const piso = control.get('pisoSalarial')?.value;
  const teto = control.get('tetoSalarial')?.value;
  return typeof piso === 'number' && typeof teto === 'number' && teto <= piso
    ? { faixaSalarialInvalida: true }
    : null;
};

@Component({
  selector: 'app-cargos',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    ButtonModule,
    DialogModule,
    InputTextModule,
    InputNumberModule,
    MessageModule,
    TableModule,
  ],
  templateUrl: './cargos.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CargosComponent implements OnInit {
  private readonly service = inject(CargoService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly fb = inject(FormBuilder);
  private readonly registros = signal<Cargo[]>([]);

  readonly carregando = signal(true);
  readonly salvando = signal(false);
  readonly dialogoVisivel = signal(false);
  readonly cargoEditando = signal<Cargo | null>(null);
  readonly termoBusca = signal('');
  readonly mensagemSucesso = signal('');
  readonly mensagemErro = signal('');

  readonly form = this.fb.group(
    {
      titulo: this.fb.control('', [textoObrigatorio, Validators.maxLength(255)]),
      cbo: this.fb.control('', Validators.maxLength(7)),
      pisoSalarial: this.fb.control<number | null>(null, [
        Validators.required,
        Validators.min(0),
        decimalValidator(2),
      ]),
      tetoSalarial: this.fb.control<number | null>(null, [
        Validators.required,
        Validators.min(0),
        decimalValidator(2),
      ]),
      ativo: this.fb.control(true),
    },
    { validators: faixaSalarialValida },
  );

  readonly cargosFiltrados = computed(() => {
    const termo = this.termoBusca().trim().toLowerCase();
    if (!termo) {
      return this.registros();
    }
    return this.registros().filter(
      (cargo) =>
        cargo.titulo.toLowerCase().includes(termo) || cargo.cbo?.toLowerCase().includes(termo),
    );
  });

  ngOnInit(): void {
    this.carregar();
  }

  abrirCriacao(): void {
    this.limparMensagens();
    this.cargoEditando.set(null);
    this.form.reset({ titulo: '', cbo: '', pisoSalarial: null, tetoSalarial: null, ativo: true });
    this.dialogoVisivel.set(true);
  }

  abrirEdicao(cargo: Cargo): void {
    this.limparMensagens();
    this.cargoEditando.set(cargo);
    this.form.reset({
      titulo: cargo.titulo,
      cbo: cargo.cbo ?? '',
      pisoSalarial: cargo.pisoSalarial,
      tetoSalarial: cargo.tetoSalarial,
      ativo: cargo.ativo,
    });
    this.dialogoVisivel.set(true);
  }

  fecharDialogo(): void {
    if (!this.salvando()) {
      this.dialogoVisivel.set(false);
    }
  }

  aoBuscar(event: Event): void {
    this.termoBusca.set((event.target as HTMLInputElement).value);
  }

  salvar(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.salvando()) {
      return;
    }

    const value = this.form.getRawValue();
    const cargo: CargoFormValue = {
      titulo: value.titulo?.trim() ?? '',
      cbo: value.cbo?.trim() ?? '',
      pisoSalarial: value.pisoSalarial ?? 0,
      tetoSalarial: value.tetoSalarial ?? 0,
      ativo: value.ativo ?? true,
    };
    const editando = this.cargoEditando();
    const operacao = editando
      ? this.service.atualizar(editando.id, cargo)
      : this.service.criar(cargo);

    this.salvando.set(true);
    this.mensagemErro.set('');
    operacao
      .pipe(
        finalize(() => this.salvando.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: () => {
          this.mensagemSucesso.set(
            editando ? 'Cargo atualizado com sucesso.' : 'Cargo cadastrado com sucesso.',
          );
          this.dialogoVisivel.set(false);
          this.carregar();
        },
        error: (error: unknown) => this.mensagemErro.set(this.mensagemDoErro(error)),
      });
  }

  campoInvalido(campo: keyof typeof this.form.controls): boolean {
    const control = this.form.controls[campo];
    return control.invalid && (control.touched || control.dirty);
  }

  mostrarValorMonetario(valor: number): string {
    return formatarValorMonetario(valor);
  }

  private carregar(): void {
    this.carregando.set(true);
    this.service
      .listarTodos()
      .pipe(
        finalize(() => this.carregando.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (cargos) => this.registros.set(cargos),
        error: (error: unknown) => this.mensagemErro.set(this.mensagemDoErro(error)),
      });
  }

  private limparMensagens(): void {
    this.mensagemSucesso.set('');
    this.mensagemErro.set('');
  }

  private mensagemDoErro(error: unknown): string {
    if (typeof error === 'object' && error !== null && 'status' in error) {
      const status = (error as { status?: number }).status;
      if (status === 401 || status === 403) {
        return 'Sua sessão não tem permissão para gerenciar cargos.';
      }
      const detail = (error as { error?: { detail?: unknown } }).error?.detail;
      if (typeof detail === 'string' && detail.trim()) {
        return detail;
      }
    }
    return 'Não foi possível concluir a operação com cargos.';
  }
}
