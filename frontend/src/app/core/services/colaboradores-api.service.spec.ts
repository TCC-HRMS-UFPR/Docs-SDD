import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';

import { ColaboradoresApiService } from './colaboradores-api.service';

describe('ColaboradoresApiService', () => {
  let service: ColaboradoresApiService;
  let httpTesting: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ColaboradoresApiService);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpTesting.verify());

  it('consulta somente colaboradores ativos com o filtro informado', () => {
    service
      .listarAtivos('maria')
      .subscribe((colaboradores) => expect(colaboradores).toHaveLength(1));

    const request = httpTesting.expectOne('/api/colaboradores?busca=maria');
    expect(request.request.method).toBe('GET');
    request.flush([
      {
        id: 7,
        nomeCompleto: 'Maria de Souza',
        cpfMascarado: '***.***.***-35',
        emailCorporativo: 'maria.souza@asgard-cloud.net',
        matricula: 'MAT-00000012',
        cargo: 'Pessoa Desenvolvedora',
        departamento: 'Tecnologia',
      },
    ]);
  });

  it('registra uma alteração contratual em endpoint separado da admissão', () => {
    service
      .atualizarContrato(7, {
        cargoId: 8,
        departamentoId: 9,
        jornadaTrabalhoId: 10,
        tipoContrato: 'CLT_PRAZO_INDETERMINADO',
        dataTerminoPrevista: null,
        remuneracaoAtual: 4200,
        clausulaAssecuratoria: false,
        rubricaIds: [11],
        dataVigencia: '2026-11-01',
        motivo: 'PROMOCAO',
      })
      .subscribe();

    const request = httpTesting.expectOne('/api/colaboradores/7/contrato');
    expect(request.request.method).toBe('PUT');
    expect(request.request.body.dataVigencia).toBe('2026-11-01');
    expect(request.request.body.motivo).toBe('PROMOCAO');
    request.flush({});
  });

  it('envia somente os campos pessoais permitidos pela manutenção de ativos', () => {
    service
      .atualizarDadosPessoais(7, {
        nomeCompleto: 'Maria de Souza',
        sexo: 'FEMININO',
        estadoCivil: 'SOLTEIRO',
        cep: '01001000',
        logradouro: 'Praça da Sé',
        numero: '100',
        complemento: null,
        bairro: 'Sé',
        cidade: 'São Paulo',
        uf: 'SP',
      })
      .subscribe();

    const request = httpTesting.expectOne('/api/colaboradores/7/dados-pessoais');
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).not.toHaveProperty('dataNascimento');
    expect(request.request.body).not.toHaveProperty('cpf');
    request.flush({});
  });
});
