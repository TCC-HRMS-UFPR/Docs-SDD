import {
  ChangeDetectionStrategy,
  Component,
  ViewEncapsulation,
  computed,
  input,
  output,
  viewChild,
} from '@angular/core';
import {
  FCanvasComponent,
  FCreateConnectionEvent,
  FFlowModule,
  FZoomDirective,
} from '@foblex/flow';
import { FluxoMotor } from './motor-folha.models';
import { analisarDependencias } from './grafo-dependencias';

@Component({
  selector: 'app-motor-grafo',
  standalone: true,
  imports: [FFlowModule],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './motor-grafo.html',
  styleUrl: './motor-grafo.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MotorGrafoComponent {
  readonly fluxo = input.required<FluxoMotor>();
  readonly selecionada = input('');
  readonly selecionar = output<string>();
  readonly conectar = output<{ origem: string; destino: string }>();
  readonly canvas = viewChild(FCanvasComponent);
  readonly zoom = viewChild(FZoomDirective);
  readonly grafo = computed(() => analisarDependencias(this.fluxo().variaveis));
  readonly posicoes = computed(() => {
    const variaveis = this.fluxo().variaveis;
    const profundidades = new Map<string, number>(),
      linhas = new Map<number, number>();
    const posicoes: Record<string, { x: number; y: number }> = {};
    for (const id of this.grafo().ordem.length ? this.grafo().ordem : variaveis.map((v) => v.id)) {
      const v = variaveis.find((v) => v.id === id)!;
      const nivel = Math.max(0, ...v.dependencias.map((d) => (profundidades.get(d) ?? -1) + 1));
      const linha = linhas.get(nivel) ?? 0;
      posicoes[id] = { x: nivel * 290, y: linha * 135 };
      profundidades.set(id, nivel);
      linhas.set(nivel, linha + 1);
    }
    return posicoes;
  });
  criarConexao(event: FCreateConnectionEvent): void {
    if (event.targetId)
      this.conectar.emit({
        origem: event.sourceId.replace(':saida', ''),
        destino: event.targetId.replace(':entrada', ''),
      });
  }
  ajustar(): void {
    this.canvas()?.fitToScreen({ x: 24, y: 24 }, false, false, 1);
  }
}
