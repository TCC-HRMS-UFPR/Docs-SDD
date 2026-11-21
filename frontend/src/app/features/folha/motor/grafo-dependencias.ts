import { Graph, alg } from '@dagrejs/graphlib';

export interface DependenciaNo {
  id: string;
  dependencias: readonly string[];
}

export interface AnaliseDependencias {
  ordem: string[];
  ciclos: string[][];
  ausentes: { origem: string; destino: string }[];
  duplicados: string[];
  arestas: { origem: string; destino: string }[];
}

export function analisarDependencias(nos: readonly DependenciaNo[]): AnaliseDependencias {
  const grafo = new Graph({ directed: true });
  const duplicados: string[] = [];
  const ausentes: AnaliseDependencias['ausentes'] = [];
  for (const no of nos) {
    if (grafo.hasNode(no.id)) duplicados.push(no.id);
    grafo.setNode(no.id);
  }
  for (const no of nos) {
    for (const origem of new Set(no.dependencias)) {
      if (!grafo.hasNode(origem)) ausentes.push({ origem, destino: no.id });
      else grafo.setEdge(origem, no.id);
    }
  }
  const ciclos = alg.findCycles(grafo);
  return {
    ordem: ciclos.length || ausentes.length || duplicados.length ? [] : alg.topsort(grafo),
    ciclos,
    ausentes,
    duplicados,
    arestas: grafo.edges().map((aresta) => ({ origem: aresta.v, destino: aresta.w })),
  };
}
