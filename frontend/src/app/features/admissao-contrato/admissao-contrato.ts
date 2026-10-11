import { dateValidator, decimalValidator } from '../../core/forms/input.validators';
import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { forkJoin, take } from 'rxjs';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { InputNumberModule } from 'primeng/inputnumber';
import { MessageModule } from 'primeng/message';
import { MultiSelectModule } from 'primeng/multiselect';
import { ProgressSpinnerModule } from 'primeng/progressspinner';
import { SelectModule } from 'primeng/select';

import {
  AdmissaoApiService,
  AdmissaoDetalheResponse,
  AtualizarContratoAdmissaoRequest,
  CargoAdmissao,
  DepartamentoAdmissao,
  JornadaTrabalhoAdmissao,
  RubricaAdmissao,
  TipoContrato,
} from '../../core/services/admissao-api.service';
import { SidebarComponent } from '../../layout/sidebar/sidebar';

interface Opcao<T extends string> {
  label: string;
  value: T;
}

@Component({
  selector: 'app-admissao-contrato',
  imports: [
    ReactiveFormsModule,
    ButtonModule,
    InputTextModule,
    InputNumberModule,
    MessageModule,
    MultiSelectModule,
    ProgressSpinnerModule,
    SelectModule,
    SidebarComponent,
  ],
  templateUrl: './admissao-contrato.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdmissaoContratoComponent {
  private readonly formBuilder = inject(FormBuilder);
  private readonly admissaoApi = inject(AdmissaoApiService);
  private readonly router = inject(Router);

  readonly admissaoId = inject(ActivatedRoute).snapshot.paramMap.get('id');
  readonly tipoContratoOptions: Opcao<TipoContrato>[] = [
    { label: 'CLT por prazo indeterminado', value: 'CLT_PRAZO_INDETERMINADO' },
    { label: 'CLT por prazo determinado', value: 'CLT_PRAZO_DETERMINADO' },
    { label: 'Estágio', value: 'ESTAGIO' },
    { label: 'Jovem aprendiz', value: 'JOVEM_APRENDIZ' },
  ];

  readonly form = this.formBuilder.group({
    cargoId: this.formBuilder.control<number | null>(null, Validators.required),
    departamentoId: this.formBuilder.control<number | null>(null, Validators.required),
    jornadaTrabalhoId: this.formBuilder.control<number | null>(null, Validators.required),
    tipoContrato: this.formBuilder.control<TipoContrato | ''>('', Validators.required),
    dataAdmissao: this.formBuilder.control('', [Validators.required, dateValidator()]),
    dataTerminoPrevista: this.formBuilder.control('', dateValidator()),
    remuneracaoAtual: this.formBuilder.control<number | null>(null, [
      Validators.required,
      Validators.min(0.01),
      decimalValidator(2),
    ]),
    clausulaAssecuratoria: this.formBuilder.control(false),
    rubricaIds: this.formBuilder.control<number[]>([]),
  });

  readonly carregando = signal(true);
  readonly salvando = signal(false);
  readonly erro = signal('');
  readonly admissao = signal<AdmissaoDetalheResponse | null>(null);
  readonly cargos = signal<CargoAdmissao[]>([]);
  readonly departamentos = signal<DepartamentoAdmissao[]>([]);
  readonly jornadas = signal<JornadaTrabalhoAdmissao[]>([]);
  readonly rubricas = signal<RubricaAdmissao[]>([]);

  constructor() {
    this.carregar();
  }

  get cargosAtivos(): CargoAdmissao[] {
    return this.cargos().filter((cargo) => cargo.ativo);
  }

  get jornadasAtivas(): JornadaTrabalhoAdmissao[] {
    return this.jornadas().filter((jornada) => jornada.ativo);
  }

  get rubricasAtivas(): RubricaAdmissao[] {
    return this.rubricas().filter((rubrica) => rubrica.ativo);
  }

  campoInvalido(campo: keyof typeof this.form.controls): boolean {
    const control = this.form.controls[campo];
    return control.invalid && (control.touched || control.dirty);
  }

  faixaSalarialInvalida(): boolean {
    const cargo = this.cargoSelecionado();
    const remuneracao = this.form.controls.remuneracaoAtual.value;
    if (!cargo || remuneracao === null || !Number.isFinite(remuneracao)) {
      return false;
    }
    return remuneracao < cargo.pisoSalarial || remuneracao > cargo.tetoSalarial;
  }

  datasInvalidas(): boolean {
    const inicio = this.form.controls.dataAdmissao.value;
    const termino = this.form.controls.dataTerminoPrevista.value;
    return Boolean(
      inicio &&
      ((termino && termino <= inicio) || inicio <= (this.admissao()?.dataNascimento ?? '')),
    );
  }

  faixaSalarialSelecionada(): string | null {
    const cargo = this.cargoSelecionado();
    if (!cargo) {
      return null;
    }
    return `${this.formatarMoeda(cargo.pisoSalarial)} a ${this.formatarMoeda(cargo.tetoSalarial)}`;
  }

  salvar(): void {
    const admissaoId = this.idNumerico();
    if (admissaoId === null || this.salvando()) {
      return;
    }

    this.erro.set('');
    this.form.markAllAsTouched();
    if (this.form.invalid || this.faixaSalarialInvalida() || this.datasInvalidas()) {
      return;
    }

    this.salvando.set(true);
    this.admissaoApi
      .atualizarContrato(admissaoId, this.criarRequest())
      .pipe(take(1))
      .subscribe({
        next: () => {
          this.salvando.set(false);
          this.router.navigate(['/rh/admissoes', admissaoId, 'revisao']);
        },
        error: (error: { status?: number; error?: { detail?: string } }) => {
          this.salvando.set(false);
          this.erro.set(
            this.mensagemDeErro(error, 'Não foi possível salvar o contrato. Tente novamente.'),
          );
        },
      });
  }

  voltarParaDocumentos(): void {
    const admissaoId = this.idNumerico();
    if (admissaoId !== null && !this.salvando()) {
      this.router.navigate(['/rh/admissoes', admissaoId, 'documentos']);
    }
  }

  formatarMoeda(valor: number): string {
    return new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(valor);
  }

  private carregar(): void {
    const admissaoId = this.idNumerico();
    if (admissaoId === null) {
      this.carregando.set(false);
      this.erro.set('Identificador de admissão inválido.');
      return;
    }

    forkJoin({
      admissao: this.admissaoApi.buscar(admissaoId),
      cargos: this.admissaoApi.listarCargos(),
      departamentos: this.admissaoApi.listarDepartamentos(),
      jornadas: this.admissaoApi.listarJornadasTrabalho(),
      rubricas: this.admissaoApi.listarRubricas(),
    })
      .pipe(take(1))
      .subscribe({
        next: ({ admissao, cargos, departamentos, jornadas, rubricas }) => {
          this.carregando.set(false);
          this.admissao.set(admissao);
          this.cargos.set(cargos);
          this.departamentos.set(departamentos);
          this.jornadas.set(jornadas);
          this.rubricas.set(rubricas);
          if (admissao.status !== 'ADMISSAO_EM_ANDAMENTO') {
            this.erro.set('Esta admissão não está disponível para alteração.');
            return;
          }
          this.preencherContratoExistente(admissao);
        },
        error: (error: { status?: number; error?: { detail?: string } }) => {
          this.carregando.set(false);
          this.erro.set(
            this.mensagemDeErro(error, 'Não foi possível carregar os dados do contrato.'),
          );
        },
      });
  }

  private preencherContratoExistente(admissao: AdmissaoDetalheResponse): void {
    if (!admissao.contrato) {
      return;
    }

    this.form.patchValue({
      cargoId: admissao.contrato.cargoId,
      departamentoId: admissao.contrato.departamentoId,
      jornadaTrabalhoId: admissao.contrato.jornadaTrabalhoId,
      tipoContrato: admissao.contrato.tipoContrato,
      dataAdmissao: admissao.contrato.dataAdmissao,
      dataTerminoPrevista: admissao.contrato.dataTerminoPrevista ?? '',
      remuneracaoAtual: admissao.contrato.remuneracaoAtual,
      clausulaAssecuratoria: admissao.contrato.clausulaAssecuratoria,
      rubricaIds: admissao.contrato.rubricas.map((rubrica) => rubrica.rubricaId),
    });
  }

  private criarRequest(): AtualizarContratoAdmissaoRequest {
    const value = this.form.getRawValue();
    return {
      cargoId: value.cargoId as number,
      departamentoId: value.departamentoId as number,
      jornadaTrabalhoId: value.jornadaTrabalhoId as number,
      tipoContrato: value.tipoContrato as TipoContrato,
      dataAdmissao: value.dataAdmissao ?? '',
      dataTerminoPrevista: value.dataTerminoPrevista || null,
      remuneracaoAtual: value.remuneracaoAtual as number,
      clausulaAssecuratoria: value.clausulaAssecuratoria ?? false,
      rubricaIds: value.rubricaIds ?? [],
    };
  }

  private cargoSelecionado(): CargoAdmissao | undefined {
    return this.cargos().find((cargo) => cargo.id === this.form.controls.cargoId.value);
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
