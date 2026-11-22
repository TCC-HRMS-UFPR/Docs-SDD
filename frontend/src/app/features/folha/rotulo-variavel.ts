const SIGLAS = new Set(['INSS', 'IRRF', 'FGTS', 'DSR', 'RAT', 'FAP', 'CBO']);

const PALAVRAS: Record<string, string> = {
  SALARIO: 'salário',
  AUXILIO: 'auxílio',
  EDUCACAO: 'educação',
  ALIQUOTA: 'alíquota',
  MINIMO: 'mínimo',
  UTEIS: 'úteis',
  REDUCAO: 'redução',
  CONTRIBUICAO: 'contribuição',
  REMUNERACAO: 'remuneração',
  EH: 'é',
};

/** "VALOR_HORAS_EXTRAS" → "Valor horas extras"; "BASE_INSS" → "Base INSS". A API continua com o nome original. */
export function rotuloVariavel(nome: string): string {
  const texto = nome
    .split('_')
    .filter(Boolean)
    .map((palavra) => {
      const maiuscula = palavra.toUpperCase();
      if (SIGLAS.has(maiuscula)) {
        return maiuscula;
      }
      return PALAVRAS[maiuscula] ?? palavra.toLowerCase();
    })
    .join(' ');
  return texto.charAt(0).toUpperCase() + texto.slice(1);
}
