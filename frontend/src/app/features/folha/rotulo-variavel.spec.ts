import { rotuloVariavel } from './rotulo-variavel';

describe('rotuloVariavel', () => {
  it('mantém siglas em maiúsculas e acentua as palavras do motor', () => {
    expect(rotuloVariavel('BASE_INSS')).toBe('Base INSS');
    expect(rotuloVariavel('SALARIO')).toBe('Salário');
    expect(rotuloVariavel('AUXILIO_EDUCACAO')).toBe('Auxílio educação');
    expect(rotuloVariavel('DSR')).toBe('DSR');
    expect(rotuloVariavel('VALOR_HORAS_EXTRAS')).toBe('Valor horas extras');
  });
});
