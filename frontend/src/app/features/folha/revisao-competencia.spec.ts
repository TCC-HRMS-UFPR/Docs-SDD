import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import Aura from '@primeuix/themes/aura';
import { providePrimeNG } from 'primeng/config';

import { AuthService } from '../../core/services/auth.service';
import { CompetenciaResponse } from './folha-api.models';
import { RevisaoCompetenciaComponent } from './revisao-competencia';
import {
  competenciaOutubro,
  folhaCamila,
  folhaSimples,
  problema,
  upload,
  uploadFalho,
} from './folha-api.exemplos';

const COMPETENCIA = '/api/fluxos-calculo/FOLHA_PAGAMENTO/competencias/2026-10';

function montar(
  gestorRh: boolean,
  competencia: CompetenciaResponse = competenciaOutubro({ status: 'CALCULADA' }),
): { fixture: ComponentFixture<RevisaoCompetenciaComponent>; http: HttpTestingController } {
  TestBed.configureTestingModule({
    imports: [RevisaoCompetenciaComponent],
    providers: [
      provideHttpClient(),
      provideHttpClientTesting(),
      provideRouter([]),
      providePrimeNG({ theme: { preset: Aura } }),
      { provide: AuthService, useValue: { hasAnyRole: () => gestorRh } },
      {
        provide: ActivatedRoute,
        useValue: { snapshot: { paramMap: convertToParamMap({ anoMes: '2026-10' }) } },
      },
    ],
  });
  const fixture = TestBed.createComponent(RevisaoCompetenciaComponent);
  const http = TestBed.inject(HttpTestingController);
  http.expectOne(COMPETENCIA).flush(competencia);
  http
    .expectOne(`${COMPETENCIA}/uploads`)
    .flush([upload({ id: 4, status: 'CALCULADO', contratosAusentes: [] }), uploadFalho()]);
  http
    .expectOne(`${COMPETENCIA}/uploads/4/folhas`)
    .flush([folhaCamila(), folhaSimples('MAT-00000008', 1500)]);
  fixture.detectChanges();
  return { fixture, http };
}

describe('RevisaoCompetenciaComponent', () => {
  afterEach(() => TestBed.inject(HttpTestingController).verify());

  it('mostra as folhas do upload em uso com os totais da API', () => {
    const { fixture } = montar(true);
    const componente = fixture.componentInstance;

    expect(componente.totais()).toEqual({
      proventos: 10826.77,
      descontos: 2717.11,
      liquido: 8109.66,
    });
    expect(fixture.nativeElement.textContent).toContain('6.609,66');

    componente.alternarFolha('MAT-00000003');
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Auxílio educação');
  });

  it('mostra a recusa do backend ao selecionar um upload que falhou', () => {
    const { fixture, http } = montar(true);
    const componente = fixture.componentInstance;

    componente.selecionarUpload(uploadFalho());
    const selecao = http.expectOne(`${COMPETENCIA}/upload-utilizado`);
    expect(selecao.request.body).toEqual({ idUpload: 3 });
    selecao.flush(problema('Só um upload CALCULADO desta competência pode ser selecionado.'), {
      status: 409,
      statusText: 'Conflict',
    });

    expect(componente.mensagemErro()).toBe(
      'Só um upload CALCULADO desta competência pode ser selecionado.',
    );
  });

  it('Funcionário de RH vê as folhas, mas não seleciona upload nem muda o status', () => {
    const { fixture } = montar(false);
    const texto = fixture.nativeElement.textContent as string;

    expect(texto).toContain('MAT-00000003');
    expect(texto).not.toContain('Usar este upload');
    expect(texto).not.toContain('Fechar competência');
  });

  it('fecha e mostra o conflito quando a transição é recusada', () => {
    const { fixture, http } = montar(true);
    const componente = fixture.componentInstance;

    componente.executar('FECHAR');
    const fechar = http.expectOne(COMPETENCIA);
    expect(fechar.request.body).toEqual({ status: 'FECHADA' });
    fechar.flush(problema('Não é possível fechar com um upload em cálculo.'), {
      status: 409,
      statusText: 'Conflict',
    });

    expect(componente.mensagemErro()).toBe('Não é possível fechar com um upload em cálculo.');
    expect(componente.status()).toBe('CALCULADA');
  });

  it('exige justificativa de 20 a 500 caracteres para reabrir e a envia ao backend', () => {
    const { fixture, http } = montar(true, competenciaOutubro());
    const componente = fixture.componentInstance;

    componente.abrirReabertura();
    componente.justificativa.setValue('   curta demais      ');
    componente.confirmarReabertura();
    componente.justificativa.setValue('x'.repeat(501));
    componente.confirmarReabertura();

    componente.justificativa.setValue('  Faltou o adicional noturno do Bruno.  ');
    componente.confirmarReabertura();
    const reabrir = http.expectOne(COMPETENCIA);
    expect(reabrir.request.body).toEqual({
      status: 'CALCULADA',
      justificativa: 'Faltou o adicional noturno do Bruno.',
    });
    reabrir.flush(competenciaOutubro({ status: 'CALCULADA' }));

    expect(componente.status()).toBe('CALCULADA');
    expect(componente.dialogoReabertura()).toBe(false);
  });

  it('publica e despublica a partir dos status certos', () => {
    const { fixture, http } = montar(true, competenciaOutubro());
    const componente = fixture.componentInstance;

    componente.executar('PUBLICAR');
    http.expectOne(COMPETENCIA).flush(competenciaOutubro({ status: 'PUBLICADA' }));
    expect(componente.status()).toBe('PUBLICADA');

    componente.executar('DESPUBLICAR');
    const despublicar = http.expectOne(COMPETENCIA);
    expect(despublicar.request.body).toEqual({ status: 'FECHADA' });
    despublicar.flush(competenciaOutubro());
    expect(componente.status()).toBe('FECHADA');
  });
});
