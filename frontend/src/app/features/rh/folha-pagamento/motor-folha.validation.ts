import { analisarDependencias } from './grafo-dependencias';
import { FluxoMotor, RubricaFolha } from './motor-folha.models';

export function validarRubrica(rubrica: RubricaFolha): string[] {
  const erros: string[] = [];
  if (!rubrica.descricao.trim() || rubrica.descricao.length > 100)
    erros.push('Informe uma descrição com até 100 caracteres.');
  if (
    !rubrica.codigo.trim() ||
    rubrica.codigo.length > 30 ||
    !/^[a-zA-Z0-9_.-]+$/.test(rubrica.codigo)
  )
    erros.push('Informe um código de até 30 letras, números, ponto, hífen ou sublinhado.');
  if (!['PROVENTO', 'DESCONTO', 'INFORMATIVA'].includes(rubrica.tipo))
    erros.push('Tipo de rubrica inválido.');
  if (!['FIXO', 'PERCENTUAL', 'FORMULA'].includes(rubrica.tipoValor))
    erros.push('Tipo de valor inválido.');
  if (rubrica.tipoValor === 'FORMULA') {
    if (!rubrica.formula.trim() || rubrica.formula.length > 500)
      erros.push('Informe a fórmula com até 500 caracteres.');
  } else if (rubrica.valor === null || !Number.isFinite(rubrica.valor) || rubrica.valor < 0)
    erros.push('Informe um valor não negativo.');
  return erros;
}

export function validarMotor(
  fluxo: FluxoMotor,
  rubricas: readonly RubricaFolha[] = [],
  vinculosPendentes: readonly string[] = [],
): string[] {
  const erros: string[] = [];
  if (!fluxo.nome.trim() || fluxo.nome.length > 100)
    erros.push('Informe um nome de fluxo com até 100 caracteres.');
  if (fluxo.variaveis.length > 100) erros.push('Use até 100 variáveis por fluxo.');
  if (new Set(fluxo.etapas.map((e) => e.id)).size !== fluxo.etapas.length)
    erros.push('Há identificadores de etapas repetidos.');
  const mapa = new Map(fluxo.variaveis.map((v) => [v.id, v]));
  for (const variavel of fluxo.variaveis) {
    const falhar = (mensagem: string) => erros.push(`${variavel.nome || variavel.id}: ${mensagem}`);
    if (!/^[a-z][a-z0-9_]{0,63}$/.test(variavel.id)) falhar('identificador inválido.');
    if (!variavel.nome.trim() || variavel.nome.length > 100)
      falhar('informe um nome com até 100 caracteres.');
    if (!['CONTRATUAL', 'ENTRADA', 'CALCULO'].includes(variavel.tipo)) falhar('tipo inválido.');
    if (
      variavel.tipo === 'CONTRATUAL' &&
      (!variavel.flagObrigatoria || variavel.tipoContratual !== 'SALARIO_BASE')
    )
      falhar('a variável contratual deve ser Salário base e obrigatória.');
    if (variavel.tipo === 'CALCULO') {
      if (!variavel.expressao.trim() || variavel.expressao.length > 1000)
        falhar('informe uma expressão com até 1000 caracteres.');
      const etapa = fluxo.etapas.find((e) => e.id === variavel.etapaId);
      if (!etapa) falhar('selecione uma etapa existente.');
      if (variavel.habilitada && etapa && !etapa.habilitada)
        falhar('um cálculo habilitado exige etapa habilitada.');
      if (variavel.flagObrigatoria) falhar('somente entradas podem alternar obrigatoriedade.');
    } else if (variavel.dependencias.length || variavel.expressao)
      falhar('entradas não possuem expressão nem dependências.');
    if (variavel.habilitada) {
      for (const id of variavel.dependencias) {
        if (mapa.has(id) && !mapa.get(id)!.habilitada)
          falhar(`dependência ${id} está desabilitada.`);
      }
      if (
        variavel.flagRubrica &&
        !vinculosPendentes.includes(variavel.id) &&
        !rubricas.some((r) => r.id === variavel.rubricaId && r.habilitada)
      )
        falhar('selecione uma rubrica ativa para os metadados da verba.');
    }
  }
  const nomes = fluxo.variaveis.map((v) => v.nome.trim().toLocaleLowerCase('pt-BR'));
  if (new Set(nomes).size !== nomes.length)
    erros.push('Use nomes distintos para as variáveis do fluxo.');
  const grafo = analisarDependencias(fluxo.variaveis);
  if (grafo.duplicados.length) erros.push('Há identificadores de variáveis repetidos.');
  for (const aresta of grafo.ausentes)
    erros.push(`${aresta.destino}: dependência ${aresta.origem} não encontrada.`);
  for (const ciclo of grafo.ciclos) erros.push(`Ciclo de dependências: ${ciclo.join(' → ')}.`);
  return erros;
}
