import { FormControl } from '@angular/forms';
import {
  cpfValidator,
  formatCep,
  formatCpf,
  pastDateValidator,
} from './admissao-dados-pessoais.validators';

describe('validações do formulário de admissão', () => {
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
