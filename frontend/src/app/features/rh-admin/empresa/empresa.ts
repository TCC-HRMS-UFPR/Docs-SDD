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
import { Empresa, EmpresaFormValue, formatarCnpj } from './empresa.models';
import { EmpresaService } from './empresa.service';

const textoObrigatorio: ValidatorFn = (control): ValidationErrors | null =>
  typeof control.value === 'string' && control.value.trim() ? null : { required: true };

@Component({
  selector: 'app-empresa',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    ButtonModule,
    DialogModule,
    InputTextModule,
    MessageModule,
    TableModule,
  ],
  templateUrl: './empresa.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EmpresaComponent implements OnInit {
  private readonly service = inject(EmpresaService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly fb = inject(FormBuilder);
  private readonly registros = signal<Empresa[]>([]);

  readonly carregando = signal(true);
  readonly salvando = signal(false);
  readonly dialogoVisivel = signal(false);
  readonly empresaEditando = signal<Empresa | null>(null);
  readonly termoBusca = signal('');
  readonly mensagemSucesso = signal('');
  readonly mensagemErro = signal('');

  readonly form = this.fb.group({
    razaoSocial: this.fb.control('', [textoObrigatorio, Validators.maxLength(180)]),
    cnpjPrincipal: this.fb.control('', [Validators.required, Validators.pattern(/^\d{14}$/)]),
    enquadramentoTributario: this.fb.control('', [textoObrigatorio, Validators.maxLength(80)]),
    aliquotaRat: this.fb.control<number | null>(null, [Validators.required, Validators.min(0)]),
    fatorFap: this.fb.control<number | null>(null, [
      Validators.required,
      Validators.min(0.5),
      Validators.max(2),
    ]),
  });

  readonly empresasFiltradas = computed(() => {
    const termo = this.termoBusca().trim().toLowerCase();
    const termoNumerico = termo.replace(/\D/g, '');
    if (!termo) {
      return this.registros();
    }
    return this.registros().filter(
      (empresa) =>
        empresa.razaoSocial.toLowerCase().includes(termo) ||
        (termoNumerico && empresa.cnpjPrincipal.includes(termoNumerico)),
    );
  });

  ngOnInit(): void {
    this.carregar();
  }

  abrirCriacao(): void {
    this.limparMensagens();
    this.empresaEditando.set(null);
    this.form.reset({
      razaoSocial: '',
      cnpjPrincipal: '',
      enquadramentoTributario: '',
      aliquotaRat: null,
      fatorFap: null,
    });
    this.dialogoVisivel.set(true);
  }

  abrirEdicao(empresa: Empresa): void {
    this.limparMensagens();
    this.empresaEditando.set(empresa);
    this.form.reset({
      razaoSocial: empresa.razaoSocial,
      cnpjPrincipal: empresa.cnpjPrincipal,
      enquadramentoTributario: empresa.enquadramentoTributario,
      aliquotaRat: empresa.aliquotaRat,
      fatorFap: empresa.fatorFap,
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

  aoDigitarCnpj(event: Event): void {
    const input = event.target as HTMLInputElement;
    const somenteDigitos = input.value.replace(/\D/g, '').slice(0, 14);
    input.value = somenteDigitos;
    this.form.controls.cnpjPrincipal.setValue(somenteDigitos);
  }

  salvar(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.salvando()) {
      return;
    }

    const value = this.form.getRawValue();
    const empresa: EmpresaFormValue = {
      razaoSocial: value.razaoSocial?.trim() ?? '',
      cnpjPrincipal: value.cnpjPrincipal ?? '',
      enquadramentoTributario: value.enquadramentoTributario?.trim() ?? '',
      aliquotaRat: value.aliquotaRat ?? 0,
      fatorFap: value.fatorFap ?? 0,
    };
    const editando = this.empresaEditando();
    const operacao = editando
      ? this.service.atualizar(editando.id, empresa)
      : this.service.criar(empresa);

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
            editando ? 'Empresa atualizada com sucesso.' : 'Empresa cadastrada com sucesso.',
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

  cnpjFormatado(cnpj: string): string {
    return formatarCnpj(cnpj);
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
        next: (empresas) => this.registros.set(empresas),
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
        return 'Sua sessão não tem permissão para gerenciar empresas.';
      }
      const detail = (error as { error?: { detail?: unknown } }).error?.detail;
      if (typeof detail === 'string' && detail.trim()) {
        return detail;
      }
    }
    return 'Não foi possível concluir a operação com empresas.';
  }
}
