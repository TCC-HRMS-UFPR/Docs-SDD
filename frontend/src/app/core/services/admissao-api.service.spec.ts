import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { AdmissaoApiService, CriarAdmissaoRequest } from './admissao-api.service';

describe('AdmissaoApiService', () => {
  let service: AdmissaoApiService;
  let httpTesting: HttpTestingController;

  const request: CriarAdmissaoRequest = {
    nomeCompleto: 'Maria de Souza',
    cpf: '11144477735',
    dataNascimento: '1995-06-15',
    sexo: 'FEMININO',
    estadoCivil: 'SOLTEIRO',
    cep: '01001000',
    logradouro: 'Praça da Sé',
    numero: '100',
    complemento: null,
    bairro: 'Sé',
    cidade: 'São Paulo',
    uf: 'SP',
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });

    service = TestBed.inject(AdmissaoApiService);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('consulta a disponibilidade do CPF pela rota protegida da admissão', () => {
    service.verificarDisponibilidadeCpf('11144477735').subscribe((response) => {
      expect(response.disponivel).toBe(true);
    });

    const httpRequest = httpTesting.expectOne('/api/admissoes/disponibilidade-cpf?cpf=11144477735');
    expect(httpRequest.request.method).toBe('GET');
    httpRequest.flush({ disponivel: true });
  });

  it('envia o primeiro passo da admissão pela API', () => {
    service.criar(request).subscribe((response) => {
      expect(response.id).toBe(7);
      expect(response.status).toBe('ADMISSAO_EM_ANDAMENTO');
    });

    const httpRequest = httpTesting.expectOne('/api/admissoes');
    expect(httpRequest.request.method).toBe('POST');
    expect(httpRequest.request.body).toEqual(request);
    httpRequest.flush({ id: 7, status: 'ADMISSAO_EM_ANDAMENTO' });
  });

  it('cancela uma admissão persistida por uma operação específica', () => {
    service.cancelar(7).subscribe((response) => {
      expect(response).toEqual({ id: 7, status: 'CANCELADA' });
    });

    const httpRequest = httpTesting.expectOne('/api/admissoes/7/cancelamento');
    expect(httpRequest.request.method).toBe('POST');
    expect(httpRequest.request.body).toEqual({});
    httpRequest.flush({ id: 7, status: 'CANCELADA' });
  });
});
