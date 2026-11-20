import { importarEventosJornada } from './jornada-importacao';

describe('importarEventosJornada', () => {
  it.each(['campo_novo', 'atrasos', '', 'constructor'])(
    'recusa a coluna sem suporte %s',
    (coluna) => {
      expect(() =>
        importarEventosJornada(`matricula;colaborador;departamento;${coluna}\nMAT;Pessoa;RH;30`),
      ).toThrow(/coluna.*(suporte|desconhecida)/i);
    },
  );
  it('converte um arquivo separado por ponto e vírgula', () => {
    const resultado = importarEventosJornada(
      [
        'matricula;cpf;colaborador;departamento;horas_normais;horas_extras_50;faltas_nao_justificadas',
        'MAT-00000001;529.982.247-25;Marina Souza;Tecnologia;176;5,5;0',
      ].join('\n'),
    );

    expect(resultado).toHaveLength(1);
    expect(resultado[0]).toMatchObject({
      linhaOrigem: 2,
      matricula: 'MAT-00000001',
      cpf: '529.982.247-25',
      colaborador: 'Marina Souza',
      horasNormais: 176,
      horasExtras50: 5.5,
    });
  });

  it('preserva delimitadores dentro de campos entre aspas', () => {
    const resultado = importarEventosJornada(
      ['matricula,colaborador,departamento', 'MAT-00000002,"Lima, Rafael",Operações'].join('\n'),
    );

    expect(resultado[0].colaborador).toBe('Lima, Rafael');
  });

  it('informa cabeçalhos obrigatórios ausentes', () => {
    expect(() => importarEventosJornada('matricula;colaborador\n1;Pessoa')).toThrowError(
      'Cabeçalho obrigatório ausente: departamento.',
    );
  });

  it('informa a linha que contém valor inválido', () => {
    expect(() =>
      importarEventosJornada(
        ['matricula;colaborador;departamento;horas_extras_50', '1;Pessoa;RH;-2'].join('\n'),
      ),
    ).toThrowError('Erro na linha 2: valor inválido para horasextras50.');
  });

  it.each(['0x10', '1e3', 'Infinity', '1.000,25'])(
    'recusa formatos não decimais no arquivo: %s',
    (value) => {
      expect(() =>
        importarEventosJornada(
          `matricula;colaborador;departamento;horas_normais\n1;Pessoa de teste;RH;${value}`,
        ),
      ).toThrowError('Erro na linha 2: valor inválido para horasnormais.');
    },
  );
  it('preserva o número físico da linha ao ignorar linhas vazias', () => {
    expect(() =>
      importarEventosJornada(
        'matricula;colaborador;departamento;horas_normais\n\nMAT;Pessoa;RH;erro',
      ),
    ).toThrow('linha 3');
  });
  it('rejeita colunas diferentes que representam o mesmo campo', () => {
    expect(() =>
      importarEventosJornada('matricula;nome;colaborador;departamento\nMAT;Pessoa;Outra;RH'),
    ).toThrow('colunas repetidas');
  });
});
