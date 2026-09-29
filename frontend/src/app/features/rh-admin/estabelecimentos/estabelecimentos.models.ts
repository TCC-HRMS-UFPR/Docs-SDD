/** Mesmo formato exposto atualmente por EstabelecimentoDTO. */
export interface Estabelecimento {
  id: number;
  nomeEstabelecimento: string;
  cnpj: string;
  empresaId: number;
}

export interface EstabelecimentoFormValue {
  nomeEstabelecimento: string;
  cnpj: string;
  empresaId: number | null;
}

export interface EmpresaOpcao {
  id: number;
  razaoSocial: string;
}

export interface EstabelecimentoLinha {
  id: number;
  nomeEstabelecimento: string;
  cnpj: string;
  nomeEmpresa: string;
}

export function formatarCnpj(cnpj: string): string {
  return cnpj.replace(/\D/g, '').replace(/^(\d{2})(\d{3})(\d{3})(\d{4})(\d{2})$/, '$1.$2.$3/$4-$5');
}
