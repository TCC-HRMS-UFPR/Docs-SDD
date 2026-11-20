export function analisarExpressao(
  texto: string,
  ids: ReadonlySet<string>,
): { dependencias: string[] } {
  if (!texto.trim() || texto.length > 1000)
    throw new Error('Use uma expressão de 1 a 1000 caracteres.');
  let pos = 0,
    tokens = 0;
  const dependencias = new Set<string>();
  const falhar = (): never => {
    throw new Error('Use identificadores cadastrados, ponto decimal, + - * / e parênteses.');
  };
  const contar = () => {
    if (++tokens > 256) throw new Error('Expressão excede 256 tokens.');
  };
  const espacos = () => {
    while (/\s/.test(texto[pos] ?? '') && pos < texto.length) pos++;
  };
  const aceitar = (c: string) => {
    espacos();
    if (texto[pos] !== c) return false;
    pos++;
    contar();
    return true;
  };
  const unario = (nivel: number): void => {
    if (nivel > 32) throw new Error('Expressão excede 32 níveis.');
    if (aceitar('+') || aceitar('-')) return unario(nivel + 1);
    if (aceitar('(')) {
      expressao(nivel + 1);
      if (!aceitar(')')) falhar();
      return;
    }
    espacos();
    const inicio = pos;
    while (/[a-zA-Z0-9_.]/.test(texto[pos] ?? '') && pos < texto.length) pos++;
    const token = texto.slice(inicio, pos);
    contar();
    if (/^[a-z][a-z0-9_]{0,63}$/.test(token)) {
      if (!ids.has(token)) throw new Error('Referência não cadastrada.');
      dependencias.add(token);
    } else if (!/^[0-9]{1,16}(\.[0-9]{1,8})?$/.test(token)) falhar();
  };
  const produto = (nivel: number) => {
    unario(nivel);
    while (aceitar('*') || aceitar('/')) unario(nivel);
  };
  const expressao = (nivel: number) => {
    produto(nivel);
    while (aceitar('+') || aceitar('-')) produto(nivel);
  };
  expressao(0);
  espacos();
  if (pos !== texto.length) falhar();
  return { dependencias: [...dependencias] };
}

export function validarExpressoes(variaveis: { id: string; expressao: string }[]): void {
  if (variaveis.length > 100) throw new Error('Catálogo limitado a 100 variáveis.');
  const ids = new Set(variaveis.map((v) => v.id));
  if (ids.size !== variaveis.length) throw new Error('Identificadores duplicados no catálogo.');
  const grafo = new Map(
    variaveis.map((v) => [
      v.id,
      v.expressao.trim() ? analisarExpressao(v.expressao, ids).dependencias : [],
    ]),
  );
  const vistos = new Set<string>(),
    pilha = new Set<string>();
  const visitar = (id: string) => {
    if (pilha.has(id)) throw new Error('As expressões contêm um ciclo.');
    if (vistos.has(id)) return;
    pilha.add(id);
    for (const dep of grafo.get(id) ?? []) visitar(dep);
    pilha.delete(id);
    vistos.add(id);
  };
  ids.forEach(visitar);
}
