import { LARGURA_COLUNA, calcularLayout } from './layout-grafo';

// Recorte do fluxo do seed: entradas e cálculos encadeados até FGTS.
const NOS = [
  { id: 'REMUNERACAO', dependencias: [] },
  { id: 'HORAS_MENSAIS', dependencias: [] },
  { id: 'HORAS_EXTRAS_50', dependencias: [] },
  { id: 'ALIQUOTA_FGTS', dependencias: [] },
  { id: 'AUXILIO_EDUCACAO', dependencias: [] },
  { id: 'SALARIO_HORA', dependencias: ['REMUNERACAO', 'HORAS_MENSAIS'] },
  { id: 'VALOR_HORAS_EXTRAS', dependencias: ['SALARIO_HORA', 'HORAS_EXTRAS_50'] },
  { id: 'BASE_INSS', dependencias: ['REMUNERACAO', 'VALOR_HORAS_EXTRAS'] },
  { id: 'FGTS', dependencias: ['BASE_INSS', 'ALIQUOTA_FGTS'] },
];

describe('calcularLayout', () => {
  const posicoes = calcularLayout(NOS);
  const coluna = (id: string) => posicoes[id].x / LARGURA_COLUNA;

  it('põe a entrada na coluna anterior ao primeiro cálculo que a usa', () => {
    expect(coluna('REMUNERACAO')).toBe(0);
    expect(coluna('HORAS_EXTRAS_50')).toBe(coluna('VALOR_HORAS_EXTRAS') - 1);
    expect(coluna('ALIQUOTA_FGTS')).toBe(coluna('FGTS') - 1);
  });

  it('mantém toda ligação da esquerda para a direita, sem nós sobrepostos', () => {
    for (const no of NOS) {
      for (const dependencia of no.dependencias) {
        expect(coluna(dependencia)).toBeLessThan(coluna(no.id));
      }
    }
    const ocupadas = new Set(Object.values(posicoes).map((p) => `${p.x}:${p.y}`));
    expect(ocupadas.size).toBe(NOS.length);
  });

  it('desenha variável solta e não trava com ciclo', () => {
    expect(coluna('AUXILIO_EDUCACAO')).toBe(0);
    const ciclo = calcularLayout([
      { id: 'A', dependencias: ['B'] },
      { id: 'B', dependencias: ['A'] },
    ]);
    expect(Object.keys(ciclo).sort()).toEqual(['A', 'B']);
  });
});
