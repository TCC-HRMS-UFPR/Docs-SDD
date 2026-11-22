import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Estabelecimento } from './estabelecimentos.models';
import { EstabelecimentoService } from './estabelecimentos.service';

describe('EstabelecimentoService', () => {
  let service: EstabelecimentoService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(EstabelecimentoService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('consulta estabelecimentos na API autenticada', () => {
    let registros: Estabelecimento[] = [];
    service.listarTodos().subscribe((value) => (registros = value));

    const request = http.expectOne('/api/estabelecimentos');
    expect(request.request.method).toBe('GET');
    request.flush([
      { id: 1, nomeEstabelecimento: 'Matriz Curitiba', cnpj: '12345678000195', empresaId: 1 },
    ]);

    expect(registros).toHaveLength(1);
  });

  it('normaliza CNPJ antes de enviá-lo ao backend', () => {
    service
      .criar({
        nomeEstabelecimento: ' Filial Londrina ',
        cnpj: '11.222.333/0001-81',
        empresaId: 1,
      })
      .subscribe();

    const request = http.expectOne('/api/estabelecimentos');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      nomeEstabelecimento: 'Filial Londrina',
      cnpj: '11222333000181',
      empresaId: 1,
    });
    request.flush({ id: 2 });
  });

  it('consulta empresas para a seleção do estabelecimento', () => {
    let empresas: { id: number; razaoSocial: string }[] = [];
    service.listarEmpresas().subscribe((value) => (empresas = value));

    http.expectOne('/api/empresas').flush([{ id: 1, razaoSocial: 'Volsung Tecnologia Ltda.' }]);

    expect(empresas).toHaveLength(1);
  });
});
