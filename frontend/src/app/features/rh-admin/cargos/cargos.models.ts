export interface Cargo {
  id: number;
  titulo: string;
  cbo: string | null;
  pisoSalarial: number;
  tetoSalarial: number;
  ativo: boolean;
}

export interface CargoFormValue {
  titulo: string;
  cbo: string;
  pisoSalarial: number;
  tetoSalarial: number;
  ativo: boolean;
}

export function formatarValorMonetario(valor: number): string {
  return valor.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
}
