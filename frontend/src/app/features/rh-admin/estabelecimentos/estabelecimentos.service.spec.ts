import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Estabelecimento } from './estabelecimentos.models';
import { EstabelecimentoService } from './estabelecimentos.service';

describe('EstabelecimentoService', () => {
  let service: EstabelecimentoService;
  let http: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(EstabelecimentoService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
    localStorage.clear();
  });

  it('carrega o JSON e inicializa o localStorage na primeira utilização', () => {
    let registros: Estabelecimento[] = [];
    service.listarTodos().subscribe((value) => (registros = value));

    http.expectOne('/mock-data/estrutura-organizacional.json').flush({
      estabelecimentos: [
        {
          id: 1,
          nomeEstabelecimento: 'Matriz Curitiba',
          cnpj: '12345678000190',
          empresaId: 1,
        },
      ],
      empresas: [{ id: 1, razaoSocial: 'Volsung Tecnologia Ltda.' }],
    });

    expect(registros).toHaveLength(1);
    expect(localStorage.getItem('volsung:estabelecimentos:v1')).toContain('Matriz Curitiba');
  });

  it('rejeita um CNPJ duplicado', () => {
    localStorage.setItem(
      'volsung:estabelecimentos:v1',
      JSON.stringify({
        registros: [
          {
            id: 1,
            nomeEstabelecimento: 'Matriz Curitiba',
            cnpj: '12345678000190',
            empresaId: 1,
          },
        ],
        empresas: [{ id: 1, razaoSocial: 'Volsung Tecnologia Ltda.' }],
      }),
    );

    let mensagem = '';
    service
      .criar({ nomeEstabelecimento: 'Outra unidade', cnpj: '12345678000190', empresaId: 1 })
      .subscribe({ error: (error: Error) => (mensagem = error.message) });

    expect(mensagem).toContain('CNPJ');
    http.expectNone('/mock-data/estrutura-organizacional.json');
  });
});
