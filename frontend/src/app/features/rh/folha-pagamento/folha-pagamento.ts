import { ChangeDetectionStrategy, Component, signal } from '@angular/core';
import { CardModule } from 'primeng/card';
import { ProgressSpinnerModule } from 'primeng/progressspinner';

@Component({
  selector: 'app-folha-pagamento',
  standalone: true,
  imports: [CardModule, ProgressSpinnerModule],
  templateUrl: './folha-pagamento.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FolhaPagamentoComponent {
  readonly carregando = signal(false);
  readonly possuiCompetencias = signal(false);
}
