import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { JornadaTrabalhoService } from './jornada.service';

describe('JornadaTrabalhoService', () => {
  let service: JornadaTrabalhoService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(JornadaTrabalhoService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('normaliza a descrição e cria uma jornada pela API protegida', () => {
    service
      .criar({
        descricao: ' 44 horas semanais ',
        horasSemanais: 44,
        horasMensais: 220,
        ativo: true,
      })
      .subscribe();

    const request = http.expectOne('/api/jornadas-trabalho');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      descricao: '44 horas semanais',
      horasSemanais: 44,
      horasMensais: 220,
      ativo: true,
    });
    request.flush({ id: 1 });
  });
});
