import {
  ChangeDetectionStrategy,
  Component,
  ViewEncapsulation,
  computed,
  input,
  output,
  viewChild,
} from '@angular/core';
import { FCanvasComponent, FFlowModule, FZoomDirective } from '@foblex/flow';

import { VariavelResponse } from '../folha-api.models';
import { analisarDependencias } from './grafo-dependencias';
import { calcularLayout } from './layout-grafo';
import { referencias } from './referencias-variaveis';

/** Visualização das dependências entre variáveis (só leitura). O backend valida ciclos e referências. */
@Component({
  selector: 'app-motor-grafo',
  imports: [FFlowModule],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './motor-grafo.html',
  styleUrl: './motor-grafo.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MotorGrafoComponent {
  readonly variaveis = input.required<VariavelResponse[]>();
  readonly selecionada = input<string | null>(null);
  readonly selecionar = output<string>();
  readonly canvas = viewChild(FCanvasComponent);
  readonly zoom = viewChild(FZoomDirective);

  readonly nos = computed(() =>
    this.variaveis().map((v) => ({ id: v.nome, dependencias: referencias(v.expressao) })),
  );
  readonly grafo = computed(() => analisarDependencias(this.nos()));
  readonly posicoes = computed(() => calcularLayout(this.nos()));
  /** Variáveis ligadas diretamente à selecionada, para destacar no desenho. */
  readonly relacionadas = computed(() => {
    const nome = this.selecionada();
    const ligadas = new Set<string>();
    if (nome) {
      for (const aresta of this.grafo().arestas) {
        if (aresta.origem === nome) ligadas.add(aresta.destino);
        if (aresta.destino === nome) ligadas.add(aresta.origem);
      }
    }
    return ligadas;
  });

  ajustar(): void {
    this.canvas()?.fitToScreen({ x: 24, y: 24 }, false, false, 1);
  }
}
