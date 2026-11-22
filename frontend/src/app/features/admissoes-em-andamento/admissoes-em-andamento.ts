import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { MessageModule } from 'primeng/message';
import { TableModule } from 'primeng/table';

import { AdmissaoApiService, AdmissaoEmAndamento } from '../../core/services/admissao-api.service';

@Component({
  selector: 'app-admissoes-em-andamento',
  imports: [ButtonModule, DialogModule, MessageModule, RouterLink, TableModule],
  templateUrl: './admissoes-em-andamento.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdmissoesEmAndamentoComponent {
  private readonly api = inject(AdmissaoApiService);
  private readonly destroyRef = inject(DestroyRef);

  readonly admissoes = signal<AdmissaoEmAndamento[]>([]);
  readonly carregando = signal(true);
  readonly erro = signal('');
  readonly sucesso = signal('');
  readonly emCancelamento = signal<AdmissaoEmAndamento | null>(null);
  readonly cancelando = signal(false);

  constructor() {
    this.carregar();
  }

  pedirCancelamento(admissao: AdmissaoEmAndamento): void {
    this.sucesso.set('');
    this.erro.set('');
    this.emCancelamento.set(admissao);
  }

  confirmarCancelamento(): void {
    const admissao = this.emCancelamento();
    if (!admissao) return;
    this.cancelando.set(true);
    this.api
      .cancelar(admissao.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.cancelando.set(false);
          this.emCancelamento.set(null);
          this.sucesso.set(`Admissão de ${admissao.nomeCompleto} cancelada.`);
          this.carregar();
        },
        error: () => {
          this.cancelando.set(false);
          this.emCancelamento.set(null);
          this.erro.set('Não foi possível cancelar a admissão. Tente novamente.');
        },
      });
  }

  private carregar(): void {
    this.carregando.set(true);
    this.api
      .listarEmAndamento()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (admissoes) => {
          this.admissoes.set(admissoes);
          this.carregando.set(false);
        },
        error: () => {
          this.carregando.set(false);
          this.erro.set('Não foi possível carregar as admissões.');
        },
      });
  }
}
