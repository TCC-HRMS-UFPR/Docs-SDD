import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import Aura from '@primeuix/themes/aura';
import { providePrimeNG } from 'primeng/config';

import { AuthService } from '../../core/services/auth.service';
import { ColaboradorInstitucional } from '../funcionarios/organograma/organograma-api.service';
import { MeusHoleritesComponent } from './meus-holerites';
import { HoleritesColaboradorComponent } from './holerites-colaborador';
import { competenciaNovembroAberta, competenciaOutubro, folhaCamila } from './folha-api.exemplos';

// Formato de OrganogramaResponse.ColaboradorInstitucional (sem CPF, endereço ou salário).
const CAMILA: ColaboradorInstitucional = {
  id: 3,
  nomeCompleto: 'Camila Souza Oliveira',
  cargoId: 4,
  cargo: 'Analista de Sistemas',
  departamentoId: 2,
  departamento: 'Tecnologia',
  estabelecimentoId: 1,
  estabelecimento: 'Matriz Curitiba',
  empresa: 'Asgard Cloud Ltda.',
  centroCusto: 'TI',
  fotoVersao: null,
};

function configurar(auth: Partial<AuthService>): HttpTestingController {
  TestBed.configureTestingModule({
    providers: [
      provideHttpClient(),
      provideHttpClientTesting(),
      providePrimeNG({ theme: { preset: Aura } }),
      { provide: AuthService, useValue: auth },
    ],
  });
  return TestBed.inject(HttpTestingController);
}

describe('MeusHoleritesComponent', () => {
  afterEach(() => TestBed.inject(HttpTestingController).verify());

  function montar(nomeNoToken: string): {
    fixture: ComponentFixture<MeusHoleritesComponent>;
    http: HttpTestingController;
  } {
    const http = configurar({ usernameAtual: () => 'colaborador-3', nomeAtual: () => nomeNoToken });
    const fixture = TestBed.createComponent(MeusHoleritesComponent);
    http.expectOne('/api/organograma/colaboradores/3').flush(CAMILA);
    http.expectOne('/api/eu/minhas-folhas/competencias').flush([
      { ano: 2026, mes: 'SETEMBRO' },
      { ano: 2026, mes: 'AGOSTO' },
    ]);
    http.expectOne('/api/eu/minhas-folhas/competencias/2026-09').flush([folhaCamila()]);
    fixture.detectChanges();
    return { fixture, http };
  }

  it('abre a competência publicada mais recente com cabeçalho institucional e sem CPF', () => {
    const { fixture } = montar('Camila Souza Oliveira');
    const texto = fixture.nativeElement.textContent as string;

    expect(texto).toContain('Setembro/2026');
    expect(texto).toContain('Asgard Cloud Ltda.');
    expect(texto).toContain('Analista de Sistemas');
    expect(texto).toContain('MAT-00000003');
    expect(texto).toContain('6.609,66');
    expect(texto).toContain('Informativos');
    expect(texto).not.toMatch(/CPF|\d{3}\.\d{3}\.\d{3}-\d{2}/);
  });

  it('troca de competência pela API do próprio usuário, sem enviar identificador', () => {
    const { fixture, http } = montar('Camila Souza Oliveira');

    fixture.componentInstance.abrir({ ano: 2026, mes: 'AGOSTO' });
    http.expectOne('/api/eu/minhas-folhas/competencias/2026-08').flush([folhaCamila()]);

    expect(fixture.componentInstance.selecionada()).toEqual({ ano: 2026, mes: 'AGOSTO' });
  });

  it('não usa o registro do organograma quando o nome não bate com o da conta', () => {
    const { fixture } = montar('Outra Pessoa');
    const texto = fixture.nativeElement.textContent as string;

    expect(texto).toContain('Outra Pessoa');
    expect(texto).not.toContain('Analista de Sistemas');
  });
});

describe('HoleritesColaboradorComponent', () => {
  afterEach(() => TestBed.inject(HttpTestingController).verify());

  it('mostra ao RH a folha da matrícula no upload em uso, marcando a prévia antes da publicação', () => {
    const http = configurar({});
    const fixture = TestBed.createComponent(HoleritesColaboradorComponent);
    fixture.componentRef.setInput('matricula', 'MAT-00000003');
    fixture.componentRef.setInput('nome', 'Camila Souza Oliveira');
    http
      .expectOne('/api/fluxos-calculo/FOLHA_PAGAMENTO/competencias')
      .flush([competenciaNovembroAberta(), competenciaOutubro()]);
    fixture.detectChanges();

    expect(fixture.componentInstance.comCalculo().map((c) => c.mes)).toEqual(['OUTUBRO']);
    fixture.componentInstance.abrir(competenciaOutubro());
    http
      .expectOne(
        '/api/fluxos-calculo/FOLHA_PAGAMENTO/competencias/2026-10/uploads/4/folhas/MAT-00000003',
      )
      .flush(folhaCamila());
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain(
      'Prévia: competência fechada, ainda não visível ao colaborador.',
    );
  });
});
