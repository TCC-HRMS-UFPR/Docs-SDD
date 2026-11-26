import { VariavelResponse } from './folha-api.models';
import { importarEventosJornada, modeloCsv } from './eventos-jornada-csv';

// Mesmo formato de VariavelResponse, com as variáveis ativas do seed de demonstração.
const VARIAVEIS: VariavelResponse[] = [
  {
    id: 1,
    nome: 'REMUNERACAO',
    tipo: 'CONTRATUAL',
    tipoRubrica: null,
    flagObrigatoria: false,
    expressao: null,
  },
  {
    id: 4,
    nome: 'HORAS_EXTRAS_50',
    tipo: 'ENTRADA',
    tipoRubrica: null,
    flagObrigatoria: true,
    expressao: null,
  },
  {
    id: 5,
    nome: 'FALTAS_DIAS',
    tipo: 'ENTRADA',
    tipoRubrica: null,
    flagObrigatoria: false,
    expressao: null,
  },
  {
    id: 6,
    nome: 'HORAS_ADICIONAL_NOTURNO',
    tipo: 'ENTRADA',
    tipoRubrica: null,
    flagObrigatoria: false,
    expressao: null,
  },
  {
    id: 14,
    nome: 'INSS',
    tipo: 'CALCULO',
    tipoRubrica: 'DESCONTO',
    flagObrigatoria: false,
    expressao: '#BASE_INSS * 0.075',
  },
];

const CABECALHO = 'matricula;HORAS_EXTRAS_50;FALTAS_DIAS;HORAS_ADICIONAL_NOTURNO';

describe('importarEventosJornada', () => {
  it('monta o corpo do upload omitindo zero e vazio das opcionais e mantendo a obrigatória com 0', () => {
    const resultado = importarEventosJornada(
      [CABECALHO, 'MAT-00000003;6;1;', 'MAT-00000004;0;0;10,5', 'MAT-00000005;0;;0'].join('\r\n'),
      VARIAVEIS,
    );

    expect(resultado.erros).toEqual([]);
    expect(resultado.itens).toEqual([
      { matricula: 'MAT-00000003', entradas: { HORAS_EXTRAS_50: 6, FALTAS_DIAS: 1 } },
      {
        matricula: 'MAT-00000004',
        entradas: { HORAS_EXTRAS_50: 0, HORAS_ADICIONAL_NOTURNO: 10.5 },
      },
      { matricula: 'MAT-00000005', entradas: { HORAS_EXTRAS_50: 0 } },
    ]);
  });

  it('aceita BOM, delimitador vírgula com ponto decimal, aspas e linhas em branco', () => {
    const resultado = importarEventosJornada(
      '\uFEFFmatricula,HORAS_EXTRAS_50,FALTAS_DIAS\n"MAT-00000001",2.25,0\n\n',
      VARIAVEIS,
    );

    expect(resultado.erros).toEqual([]);
    expect(resultado.itens).toEqual([
      { matricula: 'MAT-00000001', entradas: { HORAS_EXTRAS_50: 2.25 } },
    ]);
  });

  it('recusa célula vazia em entrada obrigatória, apontando a linha', () => {
    const resultado = importarEventosJornada(
      [CABECALHO, 'MAT-00000003;;1;0'].join('\n'),
      VARIAVEIS,
    );

    expect(resultado.itens).toEqual([]);
    expect(resultado.erros).toEqual([
      { linha: 2, mensagem: expect.stringContaining('HORAS_EXTRAS_50 é obrigatória e está vazia') },
    ]);
  });

  it('recusa no cabeçalho colunas que não são ENTRADA ativa e a falta da obrigatória', () => {
    const resultado = importarEventosJornada(
      ['matricula;FALTAS_DIAS;INSS;REMUNERACAO;BONUS_ANTIGO', 'MAT-00000003;1;0;0;0'].join('\n'),
      VARIAVEIS,
    );

    expect(resultado.itens).toEqual([]);
    expect(resultado.erros.map((erro) => erro.linha)).toEqual([1, 1, 1, 1]);
    expect(resultado.erros.map((erro) => erro.mensagem)).toEqual([
      expect.stringContaining('INSS é calculada pelo motor'),
      expect.stringContaining('REMUNERACAO é um valor do contrato'),
      expect.stringContaining('BONUS_ANTIGO não é uma entrada ativa'),
      expect.stringContaining('Falta a coluna HORAS_EXTRAS_50'),
    ]);
  });

  it('recusa matrícula repetida, valor negativo e mais de 2 casas, cada um na sua linha', () => {
    const resultado = importarEventosJornada(
      [
        CABECALHO,
        'MAT-00000003;1;0;0',
        'MAT-00000003;2;0;0',
        'MAT-00000004;-1;0;0',
        'MAT-00000005;1,255;0;0',
        'MAT-00000006;abc;0;0',
        'MAT-00000007;1;0',
      ].join('\n'),
      VARIAVEIS,
    );

    expect(resultado.itens).toEqual([]);
    expect(resultado.erros).toEqual([
      { linha: 3, mensagem: 'A matrícula MAT-00000003 já apareceu na linha 2.' },
      { linha: 4, mensagem: 'HORAS_EXTRAS_50: valor negativo não é aceito.' },
      { linha: 5, mensagem: 'HORAS_EXTRAS_50: use no máximo 2 casas decimais.' },
      { linha: 6, mensagem: 'HORAS_EXTRAS_50: "abc" não é um número válido.' },
      { linha: 7, mensagem: 'Esperava 4 colunas e encontrou 3.' },
    ]);
  });

  it('exige a coluna matricula primeiro e ao menos uma linha de dados', () => {
    expect(
      importarEventosJornada('HORAS_EXTRAS_50;matricula\n1;MAT-1', VARIAVEIS).erros[0],
    ).toEqual({
      linha: 1,
      mensagem: 'A primeira coluna deve ser "matricula".',
    });
    expect(importarEventosJornada(CABECALHO, VARIAVEIS).erros).toEqual([
      { linha: 1, mensagem: 'O arquivo precisa de um cabeçalho e de ao menos uma linha.' },
    ]);
  });

  it('recusa o arquivo sem todas as matrículas ativas e aceita o completo', () => {
    const ativas = ['MAT-1', 'MAT-2', 'MAT-3'];
    const parcial = importarEventosJornada(`${CABECALHO}\nMAT-1;0;;`, VARIAVEIS, ativas);
    expect(parcial.itens).toEqual([]);
    expect(parcial.erros).toEqual([
      {
        mensagem:
          'Faltam 2 matrículas ativas (o arquivo deve ter todos os colaboradores): MAT-2, MAT-3.',
      },
    ]);

    const completo = importarEventosJornada(
      `${CABECALHO}\nMAT-1;0;;\nMAT-2;1;;\nMAT-3;0;;`,
      VARIAVEIS,
      ativas,
    );
    expect(completo.erros).toEqual([]);
    expect(completo.itens).toHaveLength(3);
  });

  it('gera o modelo com uma linha por matrícula ativa', () => {
    expect(modeloCsv(VARIAVEIS, ['MAT-1', 'MAT-2'])).toBe(
      `${CABECALHO}\r\nMAT-1;;;\r\nMAT-2;;;\r\n`,
    );
  });

  it('gera o modelo com as variáveis ENTRADA do fluxo', () => {
    expect(modeloCsv(VARIAVEIS)).toBe(`${CABECALHO}\r\n`);
  });
});
