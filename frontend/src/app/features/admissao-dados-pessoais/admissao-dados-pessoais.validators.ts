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

    const date = new Date(`${control.value}T00:00:00`);
    return Number.isNaN(date.getTime()) || date >= startOfToday() ? { dataInvalida: true } : null;
  };
}

export function digitsOnly(value: string): string {
  return value.replace(/\D/g, '');
}

export function formatCpf(value: string): string {
  if (!isPartialCpfFormatAllowed(value)) {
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

function isPartialCpfFormatAllowed(value: string): boolean {
  return /^\d{0,11}$/.test(value) || /^\d{0,3}(\.\d{0,3})?(\.\d{0,3})?(-\d{0,2})?$/.test(value);
}

export function formatCep(value: string): string {
  const cep = digitsOnly(value).slice(0, 8);
  return cep.replace(/(\d{5})(\d)/, '$1-$2');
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
