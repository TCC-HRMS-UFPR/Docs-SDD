import { FormControl } from '@angular/forms';
import {
  cpfValidator,
  formatCep,
  formatCpf,
  pastDateValidator,
  dateValidator,
  decimalValidator,
  textoObrigatorio,
  TELEFONE_PATTERN,
  UF_PATTERN,
  formatTelefone,
  temAteQuatorzeAnos,
} from './input.validators';

describe('validações de entradas', () => {
  afterEach(() => vi.useRealTimers());

  it.each(['2024-02-30', '2023-02-29', '2024-13-01', '2024-04-31', '0000-01-01', '2024-1-01'])(
    'rejeita a data impossível %s',
    (value) => {
      expect(new FormControl(value, dateValidator()).invalid).toBe(true);
    },
  );

  it('aceita ano bissexto e rejeita nascimento hoje ou no futuro', () => {
    vi.useFakeTimers();
    vi.setSystemTime(new Date(2026, 9, 11));
    expect(new FormControl('2024-02-29', pastDateValidator()).valid).toBe(true);
    expect(new FormControl('2026-10-11', pastDateValidator()).invalid).toBe(true);
    expect(new FormControl('2026-10-12', pastDateValidator()).invalid).toBe(true);
  });

  it('trata o aniversário de 29 de fevereiro como LocalDate.plusYears no servidor', () => {
    vi.useFakeTimers();
    vi.setSystemTime(new Date(2027, 1, 27));
    expect(temAteQuatorzeAnos('2012-02-29')).toBe(true);
    vi.setSystemTime(new Date(2027, 1, 28));
    expect(temAteQuatorzeAnos('2012-02-29')).toBe(false);
  });

  it('recusa obrigatórios contendo apenas espaços', () => {
    expect(new FormControl('   ', textoObrigatorio).invalid).toBe(true);
  });

  it.each([0.001, 10.999, NaN, Infinity, 1e17])(
    'recusa o valor com precisão inválida %s',
    (value) => {
      expect(new FormControl(value, decimalValidator(2)).invalid).toBe(true);
    },
  );

  it.each([0, 0.29, 1000.01, 9999.99])(
    'aceita o valor decimal %s sem erros de ponto flutuante',
    (value) => {
      expect(new FormControl(value, decimalValidator(2)).valid).toBe(true);
    },
  );

  it('valida UF e telefone, mantendo o prefixo internacional opcional', () => {
    expect(UF_PATTERN.test('SP')).toBe(true);
    expect(UF_PATTERN.test('ZZ')).toBe(false);
    expect(TELEFONE_PATTERN.test('41999998888')).toBe(true);
    expect(TELEFONE_PATTERN.test('+55 (41) 99999-8888')).toBe(true);
    expect(TELEFONE_PATTERN.test('00000000000')).toBe(false);
    expect(TELEFONE_PATTERN.test('telefone')).toBe(false);
    expect(formatTelefone('4133334444')).toBe('(41) 3333-4444');
    expect(formatTelefone('41999998888')).toBe('(41) 99999-8888');
    expect(formatTelefone('+5541999998888')).toBe('+55 (41) 99999-8888');
  });
  it('aceita um CPF matematicamente válido', () => {
    const control = new FormControl('111.444.777-35', {
      nonNullable: true,
      validators: cpfValidator(),
    });

    expect(control.valid).toBe(true);
  });

  it('rejeita um CPF inválido', () => {
    const control = new FormControl('111.111.111-11', {
      nonNullable: true,
      validators: cpfValidator(),
    });

    expect(control.errors).toEqual({ cpfInvalido: true });
  });

  it('aplica as máscaras de CPF e CEP', () => {
    expect(formatCpf('11144477735')).toBe('111.444.777-35');
    expect(formatCep('01001000')).toBe('01001-000');
  });

  it.each(['1234567890123456', '123.456.789-012'])(
    'limita o CPF longo %s a onze dígitos',
    (value) => {
      expect(formatCpf(value)).toBe('123.456.789-01');
    },
  );

  it('preserva caracteres inválidos para que a validação os rejeite', () => {
    const control = new FormControl('111a444b777-35', {
      nonNullable: true,
      validators: cpfValidator(),
    });

    expect(formatCpf(control.value)).toBe('111a444b777-35');
    expect(control.errors).toEqual({ cpfInvalido: true });
  });

  it('aceita uma data de nascimento no passado', () => {
    const control = new FormControl('1995-06-15', {
      nonNullable: true,
      validators: pastDateValidator(),
    });

    expect(control.valid).toBe(true);
  });
});
