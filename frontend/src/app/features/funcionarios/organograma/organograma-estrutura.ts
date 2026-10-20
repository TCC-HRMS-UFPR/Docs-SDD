import {
  ColaboradorInstitucional,
  DepartamentoInstitucional,
  OrganogramaDados,
} from './organograma-api.service';

export interface FiltrosOrganograma {
  busca: string;
  unidade: number;
  departamento: number;
  cargo: number;
}

export interface NoOrganograma {
  id: string;
  departamento: DepartamentoInstitucional;
  pessoas: ColaboradorInstitucional[];
  pai: number | null;
  nivel: number;
  filhos: number;
  recolhido: boolean;
  posicao: { x: number; y: number };
}

export const normalizarBusca = (valor: string) =>
  valor
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLocaleLowerCase('pt-BR')
    .trim();

export function montarOrganograma(
  dados: OrganogramaDados,
  filtros: FiltrosOrganograma,
  recolhidos: ReadonlySet<number>,
  posicoes: ReadonlyMap<number, { x: number; y: number }>,
) {
  const departamentos = new Map(dados.departamentos.map((d) => [d.id, d]));
  const pais = new Map<number, number | null>();
  let inconsistencias = 0;
  for (const departamento of departamentos.values()) {
    const pai = departamentos.get(departamento.departamentoPaiId ?? -1);
    if (
      departamento.departamentoPaiId !== null &&
      (!pai || pai.estabelecimentoId !== departamento.estabelecimentoId)
    ) {
      inconsistencias++;
    }
    pais.set(
      departamento.id,
      pai?.estabelecimentoId === departamento.estabelecimentoId ? pai.id : null,
    );
  }
  const verificados = new Set<number>();
  for (const id of departamentos.keys()) {
    const caminho = new Set<number>();
    let atual: number | null = id;
    while (atual !== null && !verificados.has(atual)) {
      if (caminho.has(atual)) {
        pais.set(atual, null);
        inconsistencias++;
        break;
      }
      caminho.add(atual);
      atual = pais.get(atual) ?? null;
    }
    caminho.forEach((item) => verificados.add(item));
  }
  const pertenceAoRamo = (id: number, raiz: number) => {
    let atual: number | null = id;
    while (atual !== null) {
      if (atual === raiz) return true;
      atual = pais.get(atual) ?? null;
    }
    return false;
  };
  const busca = normalizarBusca(filtros.busca);
  const filtrando = !!(busca || filtros.unidade || filtros.departamento || filtros.cargo);
  const pessoas = dados.colaboradores.filter(
    (pessoa) =>
      (!filtros.unidade || pessoa.estabelecimentoId === filtros.unidade) &&
      (!filtros.departamento || pertenceAoRamo(pessoa.departamentoId, filtros.departamento)) &&
      (!filtros.cargo || pessoa.cargoId === filtros.cargo) &&
      (!busca || normalizarBusca(`${pessoa.nomeCompleto} ${pessoa.cargo}`).includes(busca)),
  );
  const contexto = new Set<number>();
  const incluirAncestrais = (id: number) => {
    let atual: number | null = id;
    while (atual !== null && departamentos.has(atual) && !contexto.has(atual)) {
      contexto.add(atual);
      atual = pais.get(atual) ?? null;
    }
  };
  if (filtrando) {
    pessoas.forEach((pessoa) => incluirAncestrais(pessoa.departamentoId));
    if (!busca && !filtros.cargo) {
      dados.departamentos
        .filter(
          (d) =>
            (!filtros.unidade || d.estabelecimentoId === filtros.unidade) &&
            (!filtros.departamento || pertenceAoRamo(d.id, filtros.departamento)),
        )
        .forEach((d) => incluirAncestrais(d.id));
    }
  } else departamentos.forEach((d) => contexto.add(d.id));
  const filhos = new Map<number | null, number[]>();
  for (const id of contexto) {
    const pai = pais.get(id) ?? null;
    filhos.set(pai, [...(filhos.get(pai) ?? []), id]);
  }
  filhos.forEach((ids) =>
    ids.sort((a, b) =>
      departamentos.get(a)!.nome.localeCompare(departamentos.get(b)!.nome, 'pt-BR'),
    ),
  );
  const pessoasPorDepartamento = new Map<number, ColaboradorInstitucional[]>();
  pessoas.forEach((pessoa) => {
    const grupo = pessoasPorDepartamento.get(pessoa.departamentoId) ?? [];
    grupo.push(pessoa);
    pessoasPorDepartamento.set(pessoa.departamentoId, grupo);
  });
  const ordem: { id: number; nivel: number }[] = [];
  const pendentes = (filhos.get(null) ?? []).map((id) => ({ id, nivel: 0 })).reverse();
  while (pendentes.length) {
    const no = pendentes.pop()!;
    ordem.push(no);
    if (filtrando || !recolhidos.has(no.id)) {
      for (const id of [...(filhos.get(no.id) ?? [])].reverse())
        pendentes.push({ id, nivel: no.nivel + 1 });
    }
  }
  const larguras = new Map<number, number>();
  for (const { id } of [...ordem].reverse()) {
    larguras.set(
      id,
      Math.max(
        1,
        (filhos.get(id) ?? []).reduce((total, filho) => total + (larguras.get(filho) ?? 0), 0),
      ),
    );
  }
  const esquerda = new Map<number | null, number>([[null, 0]]);
  const nos: NoOrganograma[] = ordem.map(({ id, nivel }) => {
    const pai = pais.get(id) ?? null;
    const inicio = esquerda.get(pai) ?? 0;
    const largura = larguras.get(id)!;
    esquerda.set(pai, inicio + largura);
    esquerda.set(id, inicio);
    return {
      id: `departamento-${id}`,
      departamento: departamentos.get(id)!,
      pessoas: pessoasPorDepartamento.get(id) ?? [],
      pai,
      nivel,
      filhos: filhos.get(id)?.length ?? 0,
      recolhido: !filtrando && recolhidos.has(id),
      posicao: posicoes.get(id) ?? { x: (inicio + (largura - 1) / 2) * 360, y: nivel * 440 },
    };
  });
  const visiveis = new Set(nos.map((no) => no.departamento.id));
  const conexoes = nos
    .filter((no) => no.pai !== null && visiveis.has(no.pai))
    .map((no) => ({
      id: `relacao-${no.departamento.id}`,
      origem: `saida-${no.pai}`,
      destino: `entrada-${no.departamento.id}`,
    }));
  return { nos, conexoes, inconsistencias, pessoas: pessoas.length, filtrando };
}
