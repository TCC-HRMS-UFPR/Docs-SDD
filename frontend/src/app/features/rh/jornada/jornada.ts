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
import { MessageModule } from 'primeng/message';
import { TableModule } from 'primeng/table';
import { finalize } from 'rxjs';
import { JornadaTrabalho, JornadaTrabalhoFormValue } from './jornada.models';
import { JornadaTrabalhoService } from './jornada.service';

const textoObrigatorio: ValidatorFn = (control): ValidationErrors | null =>
  typeof control.value === 'string' && control.value.trim() ? null : { required: true };

const horasInteirasPositivas: ValidatorFn = (control): ValidationErrors | null =>
  typeof control.value === 'number' && Number.isInteger(control.value) && control.value > 0
    ? null
    : { horasInvalidas: true };

@Component({
  selector: 'app-jornada',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    ButtonModule,
    DialogModule,
    InputTextModule,
    MessageModule,
    TableModule,
  ],
  templateUrl: './jornada.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class JornadaComponent implements OnInit {
  private readonly service = inject(JornadaTrabalhoService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly fb = inject(FormBuilder);
  private readonly registros = signal<JornadaTrabalho[]>([]);

  readonly carregando = signal(true);
  readonly salvando = signal(false);
  readonly dialogoVisivel = signal(false);
  readonly jornadaEditando = signal<JornadaTrabalho | null>(null);
  readonly termoBusca = signal('');
  readonly mensagemSucesso = signal('');
  readonly mensagemErro = signal('');

  readonly form = this.fb.group({
    descricao: this.fb.control('', [textoObrigatorio, Validators.maxLength(120)]),
    horasSemanais: this.fb.control<number | null>(null, [
      Validators.required,
      horasInteirasPositivas,
    ]),
    horasMensais: this.fb.control<number | null>(null, [
      Validators.required,
      horasInteirasPositivas,
    ]),
    ativo: this.fb.control(true),
  });

  readonly jornadasFiltradas = computed(() => {
    const termo = this.termoBusca().trim().toLowerCase();
    return termo
      ? this.registros().filter((jornada) => jornada.descricao.toLowerCase().includes(termo))
      : this.registros();
  });

  ngOnInit(): void {
    this.carregar();
  }

  abrirCriacao(): void {
    this.limparMensagens();
    this.jornadaEditando.set(null);
    this.form.reset({ descricao: '', horasSemanais: null, horasMensais: null, ativo: true });
    this.dialogoVisivel.set(true);
  }

  abrirEdicao(jornada: JornadaTrabalho): void {
    this.limparMensagens();
    this.jornadaEditando.set(jornada);
    this.form.reset({
      descricao: jornada.descricao,
      horasSemanais: jornada.horasSemanais,
      horasMensais: jornada.horasMensais,
      ativo: jornada.ativo,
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
    const jornada: JornadaTrabalhoFormValue = {
      descricao: value.descricao?.trim() ?? '',
      horasSemanais: value.horasSemanais ?? 0,
      horasMensais: value.horasMensais ?? 0,
      ativo: value.ativo ?? true,
    };
    const editando = this.jornadaEditando();
    const operacao = editando
      ? this.service.atualizar(editando.id, jornada)
      : this.service.criar(jornada);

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
            editando ? 'Jornada atualizada com sucesso.' : 'Jornada cadastrada com sucesso.',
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

  private carregar(): void {
    this.carregando.set(true);
    this.service
      .listarTodas()
      .pipe(
        finalize(() => this.carregando.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (jornadas) => this.registros.set(jornadas),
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
        return 'Sua sessão não tem permissão para gerenciar jornadas.';
      }
      const detail = (error as { error?: { detail?: unknown } }).error?.detail;
      if (typeof detail === 'string' && detail.trim()) {
        return detail;
      }
    }
    return 'Não foi possível concluir a operação com jornadas.';
  }
}
