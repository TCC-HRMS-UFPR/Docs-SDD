export const LARGURA_COLUNA = 340;
export const ALTURA_LINHA = 130;
const VARREDURAS = 6;

export interface NoLayout {
  id: string;
  dependencias: readonly string[];
}

/**
 * Posição dos nós em colunas, da esquerda (o que não depende de nada) para a direita.
 * Variável sem dependências fica na coluna anterior ao primeiro cálculo que a usa, para não
 * puxar linha por todo o grafo. A ordem em cada coluna segue a média dos vizinhos (baricentro).
 */
export function calcularLayout(nos: readonly NoLayout[]): Record<string, { x: number; y: number }> {
  const ids = new Set(nos.map((no) => no.id));
  const dependencias = new Map(
    nos.map((no) => [
      no.id,
      [...new Set(no.dependencias)].filter((d) => ids.has(d) && d !== no.id),
    ]),
  );
  const usos = new Map(nos.map((no) => [no.id, [] as string[]]));
  for (const [id, deps] of dependencias) {
    deps.forEach((dep) => usos.get(dep)!.push(id));
  }

  const coluna = new Map<string, number>();
  const visitando = new Set<string>();
  const profundidade = (id: string): number => {
    const conhecida = coluna.get(id);
    if (conhecida !== undefined) return conhecida;
    // Ciclo: o backend recusa, mas o desenho não pode travar.
    if (visitando.has(id)) return 0;
    visitando.add(id);
    const valor = Math.max(-1, ...dependencias.get(id)!.map(profundidade)) + 1;
    visitando.delete(id);
    coluna.set(id, valor);
    return valor;
  };
  nos.forEach((no) => profundidade(no.id));
  for (const no of nos) {
    const consumidores = usos.get(no.id)!;
    if (!dependencias.get(no.id)!.length && consumidores.length) {
      coluna.set(no.id, Math.max(0, Math.min(...consumidores.map((u) => coluna.get(u)!)) - 1));
    }
  }

  const colunas: string[][] = [];
  for (const no of nos) {
    (colunas[coluna.get(no.id)!] ??= []).push(no.id);
  }
  const indice = new Map<string, number>();
  colunas.forEach((c) => c?.forEach((id, i) => indice.set(id, i)));

  // Posição relativa ao centro da coluna, já que as colunas são centralizadas no desenho.
  const centro = (id: string) => indice.get(id)! - (colunas[coluna.get(id)!].length - 1) / 2;
  const ordenar = (lista: string[], vizinhos: (id: string) => string[]) => {
    const peso = new Map(
      lista.map((id) => {
        const v = vizinhos(id);
        return [id, v.length ? v.reduce((s, n) => s + centro(n), 0) / v.length : centro(id)];
      }),
    );
    lista.sort((a, b) => peso.get(a)! - peso.get(b)! || indice.get(a)! - indice.get(b)!);
    lista.forEach((id, i) => indice.set(id, i));
  };
  for (let i = 0; i < VARREDURAS; i++) {
    const vizinhos =
      i % 2 === 0 ? (id: string) => dependencias.get(id)! : (id: string) => usos.get(id)!;
    const sequencia = i % 2 === 0 ? colunas : [...colunas].reverse();
    sequencia.forEach((lista) => lista && ordenar(lista, vizinhos));
  }

  const maior = Math.max(0, ...colunas.map((c) => c?.length ?? 0));
  const posicoes: Record<string, { x: number; y: number }> = {};
  colunas.forEach((lista, x) => {
    const deslocamento = ((maior - (lista?.length ?? 0)) * ALTURA_LINHA) / 2;
    lista?.forEach((id, y) => {
      posicoes[id] = { x: x * LARGURA_COLUNA, y: deslocamento + y * ALTURA_LINHA };
    });
  });
  return posicoes;
}
