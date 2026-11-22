import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

// CNPJ numérico ou alfanumérico: 12 caracteres [0-9A-Z] e 2 dígitos verificadores.
// No cálculo do DV cada caractere vale o código ASCII menos 48 (A = 17 ... Z = 42).
const FORMATO = /^[0-9A-Z]{12}\d{2}$/;
const PESOS_PRIMEIRO = [5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2];
const PESOS_SEGUNDO = [6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2];

export function normalizarCnpj(valor: string): string {
  return valor
    .replace(/[^0-9a-zA-Z]/g, '')
    .toUpperCase()
    .slice(0, 14);
}

function digito(base: string, pesos: number[]): number {
  const soma = pesos.reduce((total, peso, i) => total + (base.charCodeAt(i) - 48) * peso, 0);
  const resto = soma % 11;
  return resto < 2 ? 0 : 11 - resto;
}

export function cnpjValido(valor: string): boolean {
  const cnpj = normalizarCnpj(valor);
  if (!FORMATO.test(cnpj) || new Set(cnpj).size === 1) return false;
  const primeiro = digito(cnpj.slice(0, 12), PESOS_PRIMEIRO);
  const segundo = digito(cnpj.slice(0, 12) + primeiro, PESOS_SEGUNDO);
  return cnpj.endsWith(`${primeiro}${segundo}`);
}

export function formatarCnpj(valor: string): string {
  const cnpj = normalizarCnpj(valor);
  return cnpj.length === 14
    ? `${cnpj.slice(0, 2)}.${cnpj.slice(2, 5)}.${cnpj.slice(5, 8)}/${cnpj.slice(8, 12)}-${cnpj.slice(12)}`
    : cnpj;
}

export function cnpjValidator(): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null =>
    !control.value || cnpjValido(String(control.value)) ? null : { cnpj: true };
}
