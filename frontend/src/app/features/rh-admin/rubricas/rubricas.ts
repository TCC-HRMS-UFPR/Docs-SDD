import {
  ChangeDetectionStrategy,
  Component,
  HostListener,
  computed,
  inject,
  signal,
} from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { DialogModule } from 'primeng/dialog';
import { ButtonModule } from 'primeng/button';
import { ModoFolhaComponent } from '../../rh/folha-pagamento/modo-folha';
import { FolhaPagamentoService } from '../../rh/folha-pagamento/folha-pagamento.service';
import {
  RubricaFolha,
  TipoRubrica,
  TipoValorRubrica,
} from '../../rh/folha-pagamento/motor-folha.models';
import { validarRubrica } from '../../rh/folha-pagamento/motor-folha.validation';
import { textoObrigatorio } from '../../../core/forms/input.validators';

@Component({
  selector: 'app-rubricas',
  standalone: true,
  imports: [
    ModoFolhaComponent,
    ReactiveFormsModule,
    FormsModule,
    RouterLink,
    DialogModule,
    ButtonModule,
  ],
  templateUrl: './rubricas.html',
  styleUrl: '../../rh/folha-pagamento/folha-config.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class RubricasComponent {
  readonly service = inject(FolhaPagamentoService);
  private readonly fb = inject(FormBuilder);
  readonly rubricas = signal<RubricaFolha[]>([]);
  readonly busca = signal('');
  readonly tipo = signal('');
  readonly status = signal('');
  readonly mensagem = signal('');
  readonly erros = signal<string[]>([]);
  readonly dialogo = signal(false);
  readonly editando = signal<string | null>(null);
  readonly form = this.fb.group({
    codigo: this.fb.nonNullable.control('', [textoObrigatorio, Validators.maxLength(30)]),
    descricao: this.fb.nonNullable.control('', [textoObrigatorio, Validators.maxLength(100)]),
    tipo: this.fb.nonNullable.control<TipoRubrica>('PROVENTO'),
    tipoValor: this.fb.nonNullable.control<TipoValorRubrica>('FIXO'),
    valor: this.fb.control<number | null>(0),
    formula: this.fb.nonNullable.control(''),
    incideINSS: this.fb.nonNullable.control(false),
    incideFGTS: this.fb.nonNullable.control(false),
    incideIRRF: this.fb.nonNullable.control(false),
    habilitada: this.fb.nonNullable.control(true),
  });
  readonly filtradas = computed(() =>
    this.rubricas()
      .filter(
        (r) =>
          (!this.busca() ||
            `${r.codigo} ${r.descricao}`.toLowerCase().includes(this.busca().toLowerCase())) &&
          (!this.tipo() || r.tipo === this.tipo()) &&
          (!this.status() || String(r.habilitada) === this.status()),
      )
      .sort((a, b) => a.tipo.localeCompare(b.tipo) || a.codigo.localeCompare(b.codigo)),
  );
  constructor() {
    if (this.service.modo() === 'DEMONSTRACAO') this.carregar();
  }
  carregar(): void {
    this.service.listarRubricas().subscribe({
      next: (r) => this.rubricas.set(r),
      error: (e: Error) => this.erros.set([e.message]),
    });
  }
  abrir(rubrica?: RubricaFolha): void {
    this.editando.set(rubrica?.id ?? null);
    this.form.reset({
      codigo: '',
      descricao: '',
      tipo: 'PROVENTO',
      tipoValor: 'FIXO',
      valor: 0,
      formula: '',
      incideINSS: false,
      incideFGTS: false,
      incideIRRF: false,
      habilitada: true,
      ...rubrica,
    });
    this.erros.set([]);
    this.dialogo.set(true);
  }
  salvar(): void {
    this.form.markAllAsTouched();
    const rubrica: RubricaFolha = {
      ...this.form.getRawValue(),
      id: this.editando() ?? crypto.randomUUID(),
    };
    this.erros.set(validarRubrica(rubrica));
    if (this.form.invalid || this.erros().length) return;
    this.service.salvarRubrica(rubrica).subscribe({
      next: () => {
        this.dialogo.set(false);
        this.mensagem.set(
          'Rubrica salva nesta sessão. Cálculos abertos vinculados foram invalidados.',
        );
        this.carregar();
      },
      error: (e: Error) => this.erros.set([e.message]),
    });
  }
  fechar(): void {
    if (!this.form.dirty || window.confirm('Descartar as alterações da rubrica?'))
      this.dialogo.set(false);
  }
  podeSair(): boolean {
    return (
      !this.dialogo() || !this.form.dirty || window.confirm('Descartar as alterações da rubrica?')
    );
  }
  @HostListener('window:beforeunload', ['$event']) antesDeSair(event: BeforeUnloadEvent): void {
    if (this.dialogo() && this.form.dirty) {
      event.preventDefault();
      event.returnValue = '';
    }
  }
  rotuloTipo(tipo: TipoRubrica): string {
    return { PROVENTO: 'Provento', DESCONTO: 'Desconto', INFORMATIVA: 'Informativa' }[tipo];
  }
}
