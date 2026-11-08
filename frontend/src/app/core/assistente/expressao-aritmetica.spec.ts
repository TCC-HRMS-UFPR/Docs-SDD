import { analisarExpressao, validarExpressoes } from './expressao-aritmetica';

describe('gramática temporária do assistente', () => {
  const ids = new Set(['salario_base', 'fator', 'a']);
  it('respeita precedência, parênteses, sinais e extrai referências únicas', () => {
    expect(analisarExpressao('salario_base * (fator + -1.50) + fator', ids).dependencias).toEqual([
      'salario_base',
      'fator',
    ]);
    expect(analisarExpressao('1 / 0', ids).dependencias).toEqual([]);
  });
  for (const texto of [
    'T(java.lang.Runtime).getRuntime()',
    '#salario_base',
    'new Object()',
    'a.b',
    '1,5',
    '1e3',
    '2^3',
    'a[0]',
    'a ? 1 : 0',
    '()',
    '2 3',
    'a +',
    'ausente',
    '1.123456789',
    'SALARIO',
    'NaN',
    '1..2',
    '1'.repeat(1001),
    '('.repeat(34) + '1' + ')'.repeat(34),
    '-'.repeat(34) + '1',
    '1+'.repeat(130) + '1',
  ]) {
    it(`recusa sintaxe não suportada: ${texto.slice(0, 40)}`, () => {
      expect(() => analisarExpressao(texto, ids)).toThrow();
    });
  }
  it('detecta ciclos, duplicação e referências ausentes', () => {
    expect(() =>
      validarExpressoes([
        { id: 'a', expressao: 'b' },
        { id: 'b', expressao: 'a' },
      ]),
    ).toThrow('ciclo');
    expect(() => validarExpressoes([{ id: 'a', expressao: 'a' }])).toThrow('ciclo');
    expect(() =>
      validarExpressoes([
        { id: 'a', expressao: '' },
        { id: 'a', expressao: '' },
      ]),
    ).toThrow('duplicados');
    expect(() => validarExpressoes([{ id: 'a', expressao: 'b' }])).toThrow('Referência');
  });
});
