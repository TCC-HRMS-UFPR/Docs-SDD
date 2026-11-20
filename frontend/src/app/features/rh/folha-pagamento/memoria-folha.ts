import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { CalculoContratoFolha } from './folha-pagamento.models';
import { ORIGENS, definicaoDemonstracao } from './fluxo-calculo';

@Component({
  selector: 'app-memoria-folha',
  standalone: true,
  templateUrl: './memoria-folha.html',
  styleUrl: './folha-config.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MemoriaFolhaComponent {
  readonly calculo = input.required<CalculoContratoFolha>();
  readonly origens = ORIGENS;
  readonly etapas = computed(() =>
    definicaoDemonstracao().etapas.filter(
      (e) => this.calculo().detalhamento?.execucao.valores[e.id] !== undefined,
    ),
  );
  private readonly moeda = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });
  formatar(valor: number | undefined, moeda = true): string {
    return valor === undefined
      ? 'Não registrado'
      : moeda
        ? this.moeda.format(valor)
        : new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 6 }).format(valor);
  }
}
