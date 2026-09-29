import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { ButtonModule } from 'primeng/button';
import { TableModule } from 'primeng/table';
import { DepartamentoLinha } from '../../departamentos.models';

@Component({
  selector: 'app-departamento-tabela',
  standalone: true,
  imports: [ButtonModule, TableModule],
  templateUrl: './departamento-tabela.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DepartamentoTabelaComponent {
  readonly registros = input.required<DepartamentoLinha[]>();
  readonly carregando = input(false);
  readonly rotuloPai = input<string | null>(null);

  readonly editar = output<DepartamentoLinha>();
  readonly excluir = output<DepartamentoLinha>();

  colspan(): number {
    return this.rotuloPai() ? 6 : 5;
  }
}
