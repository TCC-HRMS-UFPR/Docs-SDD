import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { CargoService } from './cargos.service';

describe('CargoService', () => {
  let service: CargoService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(CargoService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('normaliza e cria um cargo pela API protegida', () => {
    service
      .criar({
        titulo: ' Analista de RH ',
        cbo: ' 2524-05 ',
        pisoSalarial: 3000,
        tetoSalarial: 5000,
        ativo: true,
      })
      .subscribe();

    const request = http.expectOne('/api/cargos');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      titulo: 'Analista de RH',
      cbo: '2524-05',
      pisoSalarial: 3000,
      tetoSalarial: 5000,
      ativo: true,
    });
    request.flush({ id: 1 });
  });
});
