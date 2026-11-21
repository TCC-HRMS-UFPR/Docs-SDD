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

/** Nomes referenciados como #NOME numa expressão do motor. */
export function referencias(expressao: string | null): string[] {
  return [...new Set([...(expressao ?? '').matchAll(/#([A-Z][A-Z0-9_]*)/g)].map((m) => m[1]))];
}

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
  readonly posicoes = computed(() => {
    const dependencias = new Map(this.nos().map((no) => [no.id, no.dependencias]));
    const nivel = new Map<string, number>();
    const linhas = new Map<number, number>();
    const posicoes: Record<string, { x: number; y: number }> = {};
    const ordem = this.grafo().ordem.length ? this.grafo().ordem : [...dependencias.keys()];
    for (const nome of ordem) {
      const profundidade = Math.max(
        0,
        ...(dependencias.get(nome) ?? []).map((origem) => (nivel.get(origem) ?? -1) + 1),
      );
      const linha = linhas.get(profundidade) ?? 0;
      posicoes[nome] = { x: profundidade * 260, y: linha * 110 };
      nivel.set(nome, profundidade);
      linhas.set(profundidade, linha + 1);
    }
    return posicoes;
  });

  ajustar(): void {
    this.canvas()?.fitToScreen({ x: 24, y: 24 }, false, false, 1);
  }
}
