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

export function formatarCnpj(cnpj: string): string {
  return cnpj.replace(/\D/g, '').replace(/^(\d{2})(\d{3})(\d{3})(\d{4})(\d{2})$/, '$1.$2.$3/$4-$5');
}
