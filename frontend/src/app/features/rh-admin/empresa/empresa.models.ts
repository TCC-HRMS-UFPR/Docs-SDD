export interface Empresa {
  id: number;
  razaoSocial: string;
  cnpjPrincipal: string;
  enquadramentoTributario: string;
  aliquotaRat: number;
  fatorFap: number;
}

export interface EmpresaFormValue {
  razaoSocial: string;
  cnpjPrincipal: string;
  enquadramentoTributario: string;
  aliquotaRat: number;
  fatorFap: number;
}

export { formatarCnpj } from '../../../core/forms/cnpj';
