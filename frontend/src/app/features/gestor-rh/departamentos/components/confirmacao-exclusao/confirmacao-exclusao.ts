import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';

@Component({
  selector: 'app-confirmacao-exclusao',
  standalone: true,
  imports: [ButtonModule, DialogModule],
  templateUrl: './confirmacao-exclusao.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ConfirmacaoExclusaoComponent {
  readonly visivel = input(false);
  readonly excluindo = input(false);
  readonly titulo = input('');
  readonly mensagem = input('');

  readonly confirmar = output<void>();
  readonly cancelar = output<void>();
}
