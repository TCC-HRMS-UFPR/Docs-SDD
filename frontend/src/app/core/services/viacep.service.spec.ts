import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ViaCepService } from './viacep.service';

describe('ViaCepService', () => {
  let service: ViaCepService;
  let httpTesting: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });

    service = TestBed.inject(ViaCepService);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('adapta o retorno do ViaCEP para o formulário de endereço', () => {
    service.buscar('01001000').subscribe((endereco) => {
      expect(endereco).toEqual({
        logradouro: 'Praça da Sé',
        bairro: 'Sé',
        cidade: 'São Paulo',
        uf: 'SP',
      });
    });

    const httpRequest = httpTesting.expectOne('https://viacep.com.br/ws/01001000/json/');
    expect(httpRequest.request.method).toBe('GET');
    httpRequest.flush({
      logradouro: 'Praça da Sé',
      bairro: 'Sé',
      localidade: 'São Paulo',
      uf: 'SP',
    });
  });

  it('retorna nulo quando o CEP não existe', () => {
    service.buscar('99999999').subscribe((endereco) => {
      expect(endereco).toBeNull();
    });

    const httpRequest = httpTesting.expectOne('https://viacep.com.br/ws/99999999/json/');
    httpRequest.flush({ erro: true });
  });
});
