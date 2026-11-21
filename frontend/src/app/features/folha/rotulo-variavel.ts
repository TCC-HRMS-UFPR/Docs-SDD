/** "VALOR_HORAS_EXTRAS" → "Valor horas extras". A API continua com o nome original. */
export function rotuloVariavel(nome: string): string {
  const texto = nome.toLowerCase().replace(/_/g, ' ');
  return texto.charAt(0).toUpperCase() + texto.slice(1);
}
