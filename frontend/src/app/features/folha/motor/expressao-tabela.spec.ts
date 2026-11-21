import { TabelaExpressao, gerarExpressaoTabela, lerExpressaoTabela } from './expressao-tabela';

// Expressões reais do seed de demonstração (02-folha-pagamento.sql).
const INSS_SEED =
  '#CONTRIBUI_INSS * (#BASE_INSS <= 1621.00 ? #BASE_INSS * 0.075 : (#BASE_INSS <= 2902.84 ? #BASE_INSS * 0.09 - 24.315 : (#BASE_INSS <= 4354.27 ? #BASE_INSS * 0.12 - 111.4002 : (#BASE_INSS <= 8475.55 ? #BASE_INSS * 0.14 - 198.4856 : 988.0914))))';
const IRRF_SEED =
  '#BASE_IRRF <= 2428.80 ? 0 : (#BASE_IRRF <= 2826.65 ? #BASE_IRRF * 0.075 - 182.16 : (#BASE_IRRF <= 3751.05 ? #BASE_IRRF * 0.15 - 394.16 : (#BASE_IRRF <= 4664.68 ? #BASE_IRRF * 0.225 - 675.49 : #BASE_IRRF * 0.275 - 908.73)))';

describe('expressão de tabela', () => {
  it('reconhece a tabela do INSS do seed, com o fator multiplicador', () => {
    const tabela = lerExpressaoTabela(INSS_SEED)!;

    expect(tabela.base).toBe('BASE_INSS');
    expect(tabela.fator).toBe('CONTRIBUI_INSS');
    expect(tabela.faixas).toEqual([
      { limite: 1621, tipo: 'PERCENTUAL', aliquota: 0.075, deducao: 0, valor: 0 },
      { limite: 2902.84, tipo: 'PERCENTUAL', aliquota: 0.09, deducao: 24.315, valor: 0 },
      { limite: 4354.27, tipo: 'PERCENTUAL', aliquota: 0.12, deducao: 111.4002, valor: 0 },
      { limite: 8475.55, tipo: 'PERCENTUAL', aliquota: 0.14, deducao: 198.4856, valor: 0 },
      { limite: null, tipo: 'FIXO', aliquota: 0, deducao: 0, valor: 988.0914 },
    ]);
  });

  it('salva e reabre como a mesma tabela (INSS e IRRF do seed)', () => {
    for (const expressao of [INSS_SEED, IRRF_SEED]) {
      const tabela = lerExpressaoTabela(expressao)!;
      const gerada = gerarExpressaoTabela(tabela);

      expect(lerExpressaoTabela(gerada)).toEqual(tabela);
    }
    // O formato gerado é o mesmo do seed, a menos dos zeros à direita dos números.
    expect(gerarExpressaoTabela(lerExpressaoTabela(IRRF_SEED)!)).toBe(
      IRRF_SEED.replace('2428.80', '2428.8'),
    );
  });

  it('gera parcela somada quando a dedução é negativa e evita ruído de ponto flutuante', () => {
    const tabela: TabelaExpressao = {
      base: 'BASE',
      fator: null,
      faixas: [
        { limite: 1000, tipo: 'PERCENTUAL', aliquota: 0.14000000000000001, deducao: -10, valor: 0 },
        { limite: null, tipo: 'FIXO', aliquota: 0, deducao: 0, valor: 150 },
      ],
    };

    expect(gerarExpressaoTabela(tabela)).toBe('#BASE <= 1000 ? #BASE * 0.14 + 10 : 150');
  });

  it('não trata como tabela expressões de outro formato', () => {
    for (const expressao of [
      '#SALARIO * 0.06',
      '#HORAS_MENSAIS > 0 ? #REMUNERACAO / #HORAS_MENSAIS : 0',
      '#A <= 10 ? #B * 0.1 : 0',
      '#A <= 10 ? 1 : (#A <= 5 ? 2 : 3',
      '1621.00',
    ]) {
      expect(lerExpressaoTabela(expressao), expressao).toBeNull();
    }
  });

  it('recusa limites fora de ordem e tabela com uma faixa só', () => {
    const faixa = { tipo: 'FIXO' as const, aliquota: 0, deducao: 0, valor: 1 };
    expect(() =>
      gerarExpressaoTabela({
        base: 'B',
        fator: null,
        faixas: [
          { ...faixa, limite: 10 },
          { ...faixa, limite: 5 },
          { ...faixa, limite: null },
        ],
      }),
    ).toThrowError(/maior que o da faixa 1/);
    expect(() =>
      gerarExpressaoTabela({ base: 'B', fator: null, faixas: [{ ...faixa, limite: null }] }),
    ).toThrowError(/duas faixas/);
  });
});
