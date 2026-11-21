import { HttpClient } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ButtonModule } from 'primeng/button';
import { MessageModule } from 'primeng/message';
import { TableModule } from 'primeng/table';
import { finalize } from 'rxjs';

import { mensagemDaApi } from '../../folha/folha-api.models';

// Formato de PaginaEventosAuditoriaResponse / EventoAuditoriaResponse (backend modulo/auditoria/DTO).
export interface EventoAuditoria {
  id: number;
  ocorridoEm: string;
  atorId: string;
  nomeAtor: string | null;
  acao: string;
  entidade: string;
  entidadeId: number;
  detalhe: string | null;
}

export interface PaginaEventosAuditoria {
  itens: EventoAuditoria[];
  pagina: number;
  tamanho: number;
  totalItens: number;
  totalPaginas: number;
}

export const TAMANHO_PAGINA = 20;

/** Trilha de auditoria (HU045/HU046): só leitura, restrita ao Gestor de RH no backend. */
@Component({
  selector: 'app-logs',
  imports: [ButtonModule, MessageModule, TableModule],
  templateUrl: './logs.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LogsComponent {
  private readonly http = inject(HttpClient);
  private readonly destroyRef = inject(DestroyRef);

  readonly pagina = signal<PaginaEventosAuditoria | null>(null);
  readonly carregando = signal(true);
  readonly mensagemErro = signal('');

  constructor() {
    this.carregar(0);
  }

  carregar(numero: number): void {
    this.carregando.set(true);
    this.http
      .get<PaginaEventosAuditoria>('/api/auditoria/eventos', {
        params: { pagina: numero, tamanho: TAMANHO_PAGINA },
      })
      .pipe(
        finalize(() => this.carregando.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (pagina) => {
          this.mensagemErro.set('');
          this.pagina.set(pagina);
        },
        error: (erro: unknown) =>
          this.mensagemErro.set(
            mensagemDaApi(erro, 'Não foi possível carregar a trilha de auditoria.'),
          ),
      });
  }

  /** "REABRIR_COMPETENCIA" → "Reabrir competencia". */
  rotuloAcao(acao: string): string {
    const texto = acao.toLowerCase().replace(/_/g, ' ');
    return texto.charAt(0).toUpperCase() + texto.slice(1);
  }

  formatarInstante(instante: string): string {
    return new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'medium' }).format(
      new Date(instante),
    );
  }
}
