import { TestBed } from '@angular/core/testing';

import { HoleriteComponent } from './holerite';
import { folhaCamila } from './folha-api.exemplos';

describe('HoleriteComponent', () => {
  it('não mostra rubricas zeradas, como a insalubridade de quem não a recebe', () => {
    const folha = folhaCamila();
    folha.proventos.push({ variavel: 'INSALUBRIDADE', valor: 0 });
    folha.informativos.push({ variavel: 'OUTRO_INFORMATIVO', valor: 0 });
    const fixture = TestBed.createComponent(HoleriteComponent);
    fixture.componentRef.setInput('folha', folha);
    fixture.componentRef.setInput('cabecalho', {
      competencia: 'Agosto/2026',
      nome: null,
      matricula: 'MAT-00000003',
    });
    fixture.detectChanges();

    const texto = fixture.nativeElement.textContent as string;
    expect(texto).toContain('Auxilio educacao');
    expect(texto).not.toContain('Insalubridade');
    expect(texto).not.toContain('Outro informativo');
    expect(texto).toContain('Fgts');
  });
});
