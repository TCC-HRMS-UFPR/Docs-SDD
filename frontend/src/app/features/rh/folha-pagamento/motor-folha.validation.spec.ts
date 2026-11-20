import { TestBed } from '@angular/core/testing';
import { FOLHA_DADOS } from './folha-dados';
import { analisarDependencias } from './grafo-dependencias';
import { validarMotor, validarRubrica } from './motor-folha.validation';
import { definicaoDemonstracao, executarFluxo, validarFluxo } from './fluxo-calculo';
import { importarEntradas } from './entradas-importacao';

describe('dependências do motor e grafos', () => {
  it('ordena dependências antes dos consumidores, independentemente da ordem visual', () => {
    const r = analisarDependencias([
      { id: 'c', dependencias: ['b', 'a'] },
      { id: 'b', dependencias: ['a'] },
      { id: 'a', dependencias: [] },
    ]);
    expect(r.ordem).toEqual(['a', 'b', 'c']);
    expect(r.arestas).toHaveLength(3);
  });
  it('identifica ciclo, autorreferência, origem ausente e IDs duplicados sem criar nós implícitos', () => {
    expect(
      analisarDependencias([
        { id: 'a', dependencias: ['b'] },
        { id: 'b', dependencias: ['a'] },
      ]).ciclos[0].sort(),
    ).toEqual(['a', 'b']);
    expect(analisarDependencias([{ id: 'a', dependencias: ['a'] }]).ciclos).toEqual([['a']]);
    expect(analisarDependencias([{ id: 'a', dependencias: ['ausente'] }]).arestas).toEqual([]);
    expect(
      analisarDependencias([
        { id: 'a', dependencias: [] },
        { id: 'a', dependencias: [] },
      ]).duplicados,
    ).toEqual(['a']);
  });
  it('mantém o simulador limitado e rejeita código, ciclos e divisão por zero', () => {
    const fluxo = definicaoDemonstracao();
    expect(validarFluxo(fluxo).diagnosticos.some((d) => d.nivel === 'erro')).toBe(false);
    fluxo.etapas.find((e) => e.id === 'valor_hora')!.expressao = 'globalThis.alert(1)';
    expect(validarFluxo(fluxo).diagnosticos.some((d) => d.nivel === 'erro')).toBe(true);
    const circular = definicaoDemonstracao();
    circular.etapas.find((e) => e.id === 'valor_hora')!.referencias.a = 'liquido';
    expect(validarFluxo(circular).diagnosticos.some((d) => d.mensagem.includes('ciclo'))).toBe(
      true,
    );
    const zero = definicaoDemonstracao();
    zero.etapas.find((e) => e.id === 'valor_hora')!.expressao = 'a / 0';
    expect(
      executarFluxo(zero, {
        salarioBase: 100,
        horasNormais: 0,
        horasExtras50: 0,
        horasExtras100: 0,
        adicionalNoturno: 0,
        dsr: 0,
        faltasJustificadas: 0,
        faltasNaoJustificadas: 0,
      }).valores,
    ).toEqual({});
  });
  it('respeita tipos contratuais, obrigatoriedade, rubrica ativa e habilitação de etapas', () => {
    const dados = TestBed.inject(FOLHA_DADOS),
      fluxo = dados.listarFluxos()[0],
      rubricas = dados.listarRubricas();
    expect(validarMotor(fluxo, rubricas)).toEqual([]);
    fluxo.variaveis[0].flagObrigatoria = false;
    fluxo.etapas[0].habilitada = false;
    rubricas[1].habilitada = false;
    const erros = validarMotor(fluxo, rubricas).join(' ');
    expect(erros).toContain('contratual');
    expect(erros).toContain('etapa habilitada');
    expect(erros).toContain('rubrica ativa');
  });
  it('exige identificação e parametrização de rubricas sem impor alíquotas fiscais', () => {
    const rubrica = TestBed.inject(FOLHA_DADOS).listarRubricas()[0];
    expect(validarRubrica(rubrica)).toEqual([]);
    expect(
      validarRubrica({ ...rubrica, codigo: '', tipoValor: 'FORMULA', formula: '' }),
    ).toHaveLength(2);
    expect(validarRubrica({ ...rubrica, valor: NaN })).toContain('Informe um valor não negativo.');
  });
  it('importa entradas em formato longo e identifica duplicatas, colunas e valores inválidos', () => {
    const variaveis = TestBed.inject(FOLHA_DADOS)
      .listarFluxos()[0]
      .variaveis.filter((v) => v.tipo === 'ENTRADA');
    expect(
      importarEntradas('matricula;variavel;valor\nMAT-00000001;fator;0,1', variaveis)[0].valores,
    ).toEqual({ fator: 0.1 });
    expect(() =>
      importarEntradas('matricula;variavel;valor\nMAT;fator;0\nMAT;fator;1', variaveis),
    ).toThrow('linha 3');
    expect(() =>
      importarEntradas('matricula;variavel;valor\nMAT;inexistente;1', variaveis),
    ).toThrow('linha 2');
    expect(() =>
      importarEntradas('matricula;variavel;valor\nMAT;fator;Infinity', variaveis),
    ).toThrow('linha 2');
  });
});
