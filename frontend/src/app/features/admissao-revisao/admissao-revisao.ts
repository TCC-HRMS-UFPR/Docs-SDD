import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { forkJoin, take } from 'rxjs';
import { ButtonModule } from 'primeng/button';
import { MessageModule } from 'primeng/message';
import { ProgressSpinnerModule } from 'primeng/progressspinner';

import {
  AdmissaoApiService,
  AdmissaoDetalheResponse,
  AdmissaoEfetivadaResponse,
  CargoAdmissao,
  DepartamentoAdmissao,
  JornadaTrabalhoAdmissao,
} from '../../core/services/admissao-api.service';
import { SidebarComponent } from '../../layout/sidebar/sidebar';

@Component({
  selector: 'app-admissao-revisao',
  imports: [ButtonModule, MessageModule, ProgressSpinnerModule, SidebarComponent],
  templateUrl: './admissao-revisao.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdmissaoRevisaoComponent {
  private readonly admissaoApi = inject(AdmissaoApiService);
  private readonly router = inject(Router);

  readonly admissaoId = inject(ActivatedRoute).snapshot.paramMap.get('id');
  readonly carregando = signal(true);
  readonly efetivando = signal(false);
  readonly erro = signal('');
  readonly admissao = signal<AdmissaoDetalheResponse | null>(null);
  readonly efetivada = signal<AdmissaoEfetivadaResponse | null>(null);
  readonly cargos = signal<CargoAdmissao[]>([]);
  readonly departamentos = signal<DepartamentoAdmissao[]>([]);
  readonly jornadas = signal<JornadaTrabalhoAdmissao[]>([]);

  constructor() {
    this.carregar();
  }

  efetivar(): void {
    const admissaoId = this.idNumerico();
    if (admissaoId === null || this.efetivando() || this.efetivada()) {
      return;
    }

    this.erro.set('');
    this.efetivando.set(true);
    this.admissaoApi
      .efetivar(admissaoId)
      .pipe(take(1))
      .subscribe({
        next: (resultado) => {
          this.efetivando.set(false);
          this.efetivada.set(resultado);
        },
        error: (error: { status?: number; error?: { detail?: string } }) => {
          this.efetivando.set(false);
          this.erro.set(
            this.mensagemDeErro(error, 'Não foi possível efetivar a admissão. Tente novamente.'),
          );
        },
      });
  }

  voltarParaContrato(): void {
    const admissaoId = this.idNumerico();
    if (admissaoId !== null && !this.efetivando() && !this.efetivada()) {
      this.router.navigate(['/rh/admissoes', admissaoId, 'contrato']);
    }
  }

  concluir(): void {
    if (!this.efetivando() && this.efetivada()) {
      this.router.navigate(['/dashboard']);
    }
  }

  nomeCargo(id: number): string {
    return this.cargos().find((cargo) => cargo.id === id)?.titulo ?? `Cargo #${id}`;
  }

  nomeDepartamento(id: number): string {
    return (
      this.departamentos().find((departamento) => departamento.id === id)?.nomeDepartamento ??
      `Departamento #${id}`
    );
  }

  nomeJornada(id: number): string {
    const jornada = this.jornadas().find((item) => item.id === id);
    return jornada ? `${jornada.descricao} (${jornada.horasMensais}h/mês)` : `Jornada #${id}`;
  }

  formatarCpf(cpf: string): string {
    return cpf.replace(/(\d{3})(\d{3})(\d{3})(\d{2})/, '$1.$2.$3-$4');
  }

  formatarData(data: string): string {
    return new Intl.DateTimeFormat('pt-BR', { timeZone: 'UTC' }).format(
      new Date(`${data}T00:00:00Z`),
    );
  }

  formatarMoeda(valor: number): string {
    return new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(valor);
  }

  rotuloSexo(sexo: string): string {
    return sexo === 'MASCULINO' ? 'Masculino' : 'Feminino';
  }

  rotuloEstadoCivil(estadoCivil: string): string {
    return (
      {
        SOLTEIRO: 'Solteiro(a)',
        CASADO: 'Casado(a)',
        DIVORCIADO: 'Divorciado(a)',
        VIUVO: 'Viúvo(a)',
        SEPARADO: 'Separado(a)',
      }[estadoCivil] ?? estadoCivil
    );
  }

  rotuloParentesco(parentesco: string): string {
    return (
      {
        CONJUGE: 'Cônjuge',
        FILHO_A: 'Filho(a)',
        ENTEADO_A: 'Enteado(a)',
        PAI_MAE: 'Pai ou mãe',
        OUTRO: 'Outro',
      }[parentesco] ?? parentesco
    );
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
    })
      .pipe(take(1))
      .subscribe({
        next: ({ admissao, cargos, departamentos, jornadas }) => {
          this.carregando.set(false);
          this.admissao.set(admissao);
          this.cargos.set(cargos);
          this.departamentos.set(departamentos);
          this.jornadas.set(jornadas);
          if (admissao.status !== 'ADMISSAO_EM_ANDAMENTO') {
            this.erro.set('Esta admissão não está disponível para efetivação.');
          } else if (!admissao.contrato) {
            this.erro.set('Informe os dados contratuais antes de revisar a admissão.');
          }
        },
        error: (error: { status?: number; error?: { detail?: string } }) => {
          this.carregando.set(false);
          this.erro.set(this.mensagemDeErro(error, 'Não foi possível carregar a admissão.'));
        },
      });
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
      return 'Sua sessão não tem permissão para efetivar esta admissão.';
    }
    return error.error?.detail ?? fallback;
  }
}
