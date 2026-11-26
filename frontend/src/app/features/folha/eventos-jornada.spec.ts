import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import Aura from '@primeuix/themes/aura';
import { providePrimeNG } from 'primeng/config';

import { CompetenciaResponse, UploadResponse } from './folha-api.models';
import { EventosJornadaComponent, INTERVALO_ACOMPANHAMENTO_MS } from './eventos-jornada';
import {
  VARIAVEIS_SEED,
  competenciaNovembroAberta,
  competenciaOutubro,
  upload,
} from './folha-api.exemplos';

const BASE = '/api/fluxos-calculo/FOLHA_PAGAMENTO';

function montar(
  anoMes: string,
  competencia: CompetenciaResponse,
  uploads: UploadResponse[] = [],
  matriculasAtivas: string[] = ['MAT-00000003', 'MAT-00000004'],
): { fixture: ComponentFixture<EventosJornadaComponent>; http: HttpTestingController } {
  TestBed.configureTestingModule({
    imports: [EventosJornadaComponent],
    providers: [
      provideHttpClient(),
      provideHttpClientTesting(),
      provideRouter([]),
      providePrimeNG({ theme: { preset: Aura } }),
      {
        provide: ActivatedRoute,
        useValue: { snapshot: { paramMap: convertToParamMap({ anoMes }) } },
      },
    ],
  });
  const fixture = TestBed.createComponent(EventosJornadaComponent);
  const http = TestBed.inject(HttpTestingController);
  http.expectOne(`${BASE}/competencias/${anoMes}`).flush(competencia);
  http.expectOne(`${BASE}/variaveis`).flush(VARIAVEIS_SEED);
  http.expectOne(`${BASE}/competencias/${anoMes}/uploads`).flush(uploads);
  http
    .expectOne((requisicao) => requisicao.url === '/api/colaboradores')
    .flush(matriculasAtivas.map((matricula, indice) => ({ id: indice + 1, matricula })));
  fixture.detectChanges();
  return { fixture, http };
}

async function selecionar(componente: EventosJornadaComponent, csv: string): Promise<void> {
  const input = document.createElement('input');
  Object.defineProperty(input, 'files', { value: [new File([csv], 'eventos.csv')] });
  await componente.selecionarArquivo({ target: input } as unknown as Event);
}

describe('EventosJornadaComponent', () => {
  afterEach(() => {
    vi.useRealTimers();
    TestBed.inject(HttpTestingController).verify();
  });

  it('envia o CSV válido como JSON e acompanha o cálculo até terminar', async () => {
    vi.useFakeTimers();
    const { fixture, http } = montar('2026-11', competenciaNovembroAberta());
    const componente = fixture.componentInstance;

    await selecionar(
      componente,
      'matricula;HORAS_EXTRAS_50;FALTAS_DIAS\nMAT-00000003;6;0\nMAT-00000004;0;2',
    );
    componente.enviar();
    const envio = http.expectOne(`${BASE}/competencias/2026-11/uploads`);
    // FALTAS_DIAS = 0 é opcional e não vai; HORAS_EXTRAS_50 = 0 é obrigatória e vai.
    expect(envio.request.body).toEqual([
      { matricula: 'MAT-00000003', entradas: { HORAS_EXTRAS_50: 6 } },
      { matricula: 'MAT-00000004', entradas: { HORAS_EXTRAS_50: 0, FALTAS_DIAS: 2 } },
    ]);
    envio.flush(upload({ id: 6 }), { status: 201, statusText: 'Created' });
    expect(componente.acompanhando()?.id).toBe(6);

    vi.advanceTimersByTime(INTERVALO_ACOMPANHAMENTO_MS);
    http
      .expectOne(`${BASE}/competencias/2026-11/uploads/6`)
      .flush({ upload: upload({ id: 6 }), entradasColaborador: [] });
    vi.advanceTimersByTime(INTERVALO_ACOMPANHAMENTO_MS);
    http
      .expectOne(`${BASE}/competencias/2026-11/uploads/6`)
      .flush({ upload: upload({ id: 6, status: 'CALCULADO' }), entradasColaborador: [] });
    http
      .expectOne(`${BASE}/competencias/2026-11`)
      .flush({ ...competenciaNovembroAberta(), status: 'CALCULADA', idUploadUtilizado: 6 });

    expect(componente.acompanhando()).toBeNull();
    expect(componente.uploads()[0].status).toBe('CALCULADO');
    expect(componente.competencia()?.status).toBe('CALCULADA');
  });

  it('aponta os erros por linha e não chama a API', async () => {
    const { fixture } = montar('2026-11', competenciaNovembroAberta());
    const componente = fixture.componentInstance;

    await selecionar(componente, 'matricula;HORAS_EXTRAS_50;INSS\nMAT-00000003;;0');
    componente.enviar();
    fixture.detectChanges();

    const texto = fixture.nativeElement.textContent as string;
    expect(texto).toContain('Linha 1: INSS é calculada pelo motor');
    expect(componente.importacao()?.itens).toEqual([]);
  });

  it('recusa o CSV que não tem todas as matrículas ativas', async () => {
    const { fixture } = montar('2026-11', competenciaNovembroAberta());
    const componente = fixture.componentInstance;

    await selecionar(componente, 'matricula;HORAS_EXTRAS_50\nMAT-00000003;2');
    componente.enviar();
    fixture.detectChanges();

    const texto = fixture.nativeElement.textContent as string;
    expect(texto).toContain('Faltam 1 matrícula ativa');
    expect(texto).toContain('MAT-00000004');
    expect(componente.importacao()?.itens).toEqual([]);
  });

  it('fica só para consulta quando a competência está fechada', () => {
    const { fixture } = montar('2026-10', competenciaOutubro(), [
      upload({ id: 4, status: 'CALCULADO' }),
    ]);

    expect(fixture.componentInstance.aceitaUploads()).toBe(false);
    expect(fixture.nativeElement.querySelector('#arquivo-eventos')).toBeNull();
    expect(fixture.nativeElement.textContent).toContain('não aceita novos');
  });

  it('retoma o acompanhamento de um upload que já estava calculando', () => {
    vi.useFakeTimers();
    const { fixture, http } = montar('2026-11', competenciaNovembroAberta(), [upload()]);

    expect(fixture.componentInstance.acompanhando()?.id).toBe(5);
    vi.advanceTimersByTime(INTERVALO_ACOMPANHAMENTO_MS);
    http.expectOne(`${BASE}/competencias/2026-11/uploads/5`).flush({
      upload: upload({ status: 'FALHO', mensagemFalha: 'Contrato MAT-00000009 não recebe folha.' }),
      entradasColaborador: [],
    });
    http.expectOne(`${BASE}/competencias/2026-11`).flush(competenciaNovembroAberta());
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Contrato MAT-00000009 não recebe folha.');
  });
});
