import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { EmpresaService } from './empresa.service';

describe('EmpresaService', () => {
  let service: EmpresaService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(EmpresaService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('normaliza CNPJ antes de criar uma empresa', () => {
    service
      .criar({
        razaoSocial: ' Volsung Tecnologia Ltda. ',
        cnpjPrincipal: '12.345.678/0001-90',
        enquadramentoTributario: ' Lucro Presumido ',
        aliquotaRat: 2,
        fatorFap: 1,
      })
      .subscribe();

    const request = http.expectOne('/api/empresas');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      razaoSocial: 'Volsung Tecnologia Ltda.',
      cnpjPrincipal: '12345678000190',
      enquadramentoTributario: 'Lucro Presumido',
      aliquotaRat: 2,
      fatorFap: 1,
    });
    request.flush({ id: 1 });
  });
});
