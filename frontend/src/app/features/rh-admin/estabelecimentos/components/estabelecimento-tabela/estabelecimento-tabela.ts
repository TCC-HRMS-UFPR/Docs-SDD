import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { ButtonModule } from 'primeng/button';
import { TableModule } from 'primeng/table';
import { EstabelecimentoLinha, formatarCnpj } from '../../estabelecimentos.models';

@Component({
  selector: 'app-estabelecimento-tabela',
  standalone: true,
  imports: [ButtonModule, TableModule],
  templateUrl: './estabelecimento-tabela.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EstabelecimentoTabelaComponent {
  readonly registros = input.required<EstabelecimentoLinha[]>();
  readonly carregando = input(false);
  readonly editar = output<EstabelecimentoLinha>();
  readonly excluir = output<EstabelecimentoLinha>();

  cnpjFormatado(cnpj: string): string {
    return formatarCnpj(cnpj);
  }
}
