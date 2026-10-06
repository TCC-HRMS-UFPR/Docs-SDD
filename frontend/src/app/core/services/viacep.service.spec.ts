import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { vi } from 'vitest';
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
    httpTesting.verify({ ignoreCancelled: true });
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

  it('interrompe a consulta quando o ViaCEP excede o tempo limite', () => {
    vi.useFakeTimers();
    let erro: unknown;
    service.buscar('01001000').subscribe({ error: (valor) => (erro = valor) });
    httpTesting.expectOne('https://viacep.com.br/ws/01001000/json/');

    vi.advanceTimersByTime(5000);

    expect((erro as { name: string }).name).toBe('TimeoutError');
    vi.useRealTimers();
  });
});
