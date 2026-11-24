/** Nomes referenciados como #NOME numa expressão do motor. */
export function referencias(expressao: string | null): string[] {
  return [...new Set([...(expressao ?? '').matchAll(/#([A-Z][A-Z0-9_]*)/g)].map((m) => m[1]))];
}

/** Quem usa `nome`, direta ou indiretamente, dos mais próximos aos mais distantes. */
export function dependentes(
  variaveis: readonly { nome: string; expressao: string | null }[],
  nome: string,
): string[] {
  const usos = variaveis.map((v) => ({ nome: v.nome, refs: referencias(v.expressao) }));
  const resultado: string[] = [];
  const visitados = new Set([nome]);
  const fila = [nome];
  while (fila.length) {
    const atual = fila.shift()!;
    for (const uso of usos) {
      if (!visitados.has(uso.nome) && uso.refs.includes(atual)) {
        visitados.add(uso.nome);
        resultado.push(uso.nome);
        fila.push(uso.nome);
      }
    }
  }
  return resultado;
}
