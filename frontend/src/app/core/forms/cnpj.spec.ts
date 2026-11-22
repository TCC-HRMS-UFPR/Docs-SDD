import { cnpjValido, formatarCnpj, normalizarCnpj } from './cnpj';

describe('CNPJ', () => {
  it('aceita CNPJ numérico e alfanumérico', () => {
    expect(cnpjValido('11.222.333/0001-81')).toBe(true);
    expect(cnpjValido('12.ABC.345/01DE-35')).toBe(true);
    expect(cnpjValido('12abc34501de35')).toBe(true);
  });

  it('recusa dígito verificador errado e sequências repetidas', () => {
    expect(cnpjValido('12ABC34501DE36')).toBe(false);
    expect(cnpjValido('00000000000000')).toBe(false);
    expect(cnpjValido('12ABC34501DEAB')).toBe(false);
  });

  it('normaliza e formata', () => {
    expect(normalizarCnpj('12.abc.345/01de-35')).toBe('12ABC34501DE35');
    expect(formatarCnpj('12ABC34501DE35')).toBe('12.ABC.345/01DE-35');
  });
});
