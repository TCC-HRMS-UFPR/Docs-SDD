import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

export function cpfValidator(): ValidatorFn {
  return (control: AbstractControl<string>): ValidationErrors | null => {
    const value = control.value;

    if (!value) {
      return null;
    }

    if (!isCpfFormatAllowed(value)) {
      return { cpfInvalido: true };
    }

    const cpf = digitsOnly(value);

    if (cpf.length !== 11 || new Set(cpf).size === 1) {
      return { cpfInvalido: true };
    }

    return digitIsValid(cpf, 9) && digitIsValid(cpf, 10) ? null : { cpfInvalido: true };
  };
}

export function pastDateValidator(): ValidatorFn {
  return (control: AbstractControl<string>): ValidationErrors | null => {
    if (!control.value) {
      return null;
    }

    const date = parseDate(control.value);
    return !date || date >= startOfToday() ? { dataInvalida: true } : null;
  };
}

export function digitsOnly(value: string): string {
  return value.replace(/\D/g, '');
}

export function formatCpf(value: string): string {
  if (!/^[\d.-]*$/.test(value)) {
    return value;
  }

  const cpf = digitsOnly(value).slice(0, 11);
  return cpf
    .replace(/(\d{3})(\d)/, '$1.$2')
    .replace(/(\d{3})(\d)/, '$1.$2')
    .replace(/(\d{3})(\d{1,2})$/, '$1-$2');
}

function isCpfFormatAllowed(value: string): boolean {
  return /^\d{11}$/.test(value) || /^\d{3}\.\d{3}\.\d{3}-\d{2}$/.test(value);
}

export function formatCep(value: string): string {
  const cep = digitsOnly(value).slice(0, 8);
  return cep.replace(/(\d{5})(\d)/, '$1-$2');
}

export const textoObrigatorio: ValidatorFn = (control) =>
  typeof control.value === 'string' && control.value.trim() ? null : { required: true };

export const UF_PATTERN =
  /^(AC|AL|AP|AM|BA|CE|DF|ES|GO|MA|MT|MS|MG|PA|PB|PR|PE|PI|RJ|RN|RS|RO|RR|SC|SP|SE|TO)$/i;
export const TELEFONE_PATTERN = /^(\+55 ?)?(\([1-9]\d\) ?|[1-9]\d)[2-9]\d{3,4}-?\d{4}$/;

export function dateValidator(): ValidatorFn {
  return (control) => (!control.value || parseDate(control.value) ? null : { dataInvalida: true });
}

export function parseDate(value: string): Date | null {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) {
    return null;
  }
  const [year, month, day] = value.split('-').map(Number);
  if (year < 1) {
    return null;
  }
  const date = new Date(0);
  date.setHours(0, 0, 0, 0);
  date.setFullYear(year, month - 1, day);
  return date.getFullYear() === year && date.getMonth() === month - 1 && date.getDate() === day
    ? date
    : null;
}

export function temAteQuatorzeAnos(value: string): boolean {
  const nascimento = parseDate(value);
  const hoje = startOfToday();
  if (!nascimento || nascimento >= hoje) {
    return false;
  }
  const limite = new Date(nascimento);
  limite.setFullYear(nascimento.getFullYear() + 15);
  // LocalDate.plusYears também ajusta 29 de fevereiro para 28 em ano não bissexto.
  if (limite.getMonth() !== nascimento.getMonth()) {
    limite.setDate(0);
  }
  return hoje < limite;
}

export function decimalValidator(casas: number, inteiros = 17): ValidatorFn {
  return (control) => {
    const value = control.value;
    if (value === null || value === '') {
      return null;
    }
    if (typeof value !== 'number' || !Number.isFinite(value) || Math.abs(value) >= 10 ** inteiros) {
      return { numeroInvalido: true };
    }
    const scaled = value * 10 ** casas;
    return Number.isSafeInteger(Math.round(scaled)) &&
      Math.abs(scaled - Math.round(scaled)) <= Number.EPSILON * Math.max(1, Math.abs(scaled))
      ? null
      : { decimaisInvalidos: true };
  };
}

export function formatTelefone(value: string): string {
  if (!TELEFONE_PATTERN.test(value)) {
    return value;
  }
  const prefix = value.startsWith('+55') ? '+55 ' : '';
  const digits = digitsOnly(value.startsWith('+55') ? value.slice(3) : value);
  return `${prefix}(${digits.slice(0, 2)}) ${digits.slice(2, -4)}-${digits.slice(-4)}`;
}

function digitIsValid(cpf: string, position: number): boolean {
  let sum = 0;
  let weight = position + 1;

  for (let index = 0; index < position; index += 1) {
    sum += Number(cpf[index]) * weight;
    weight -= 1;
  }

  const remainder = (sum * 10) % 11;
  const expected = remainder === 10 ? 0 : remainder;
  return Number(cpf[position]) === expected;
}

function startOfToday(): Date {
  const today = new Date();
  return new Date(today.getFullYear(), today.getMonth(), today.getDate());
}
