import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';

import { ColaboradoresApiService } from './colaboradores-api.service';
import colaboradorGravado from '../../../testing/api/colaborador-detalhe.json';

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
        emailPessoal: 'maria.souza@example.com',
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
        rg: null,
        emailPessoal: 'maria.souza@example.com',
        telefone: null,
      })
      .subscribe();

    const request = httpTesting.expectOne('/api/colaboradores/7/dados-pessoais');
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).not.toHaveProperty('dataNascimento');
    expect(request.request.body).not.toHaveProperty('cpf');
    request.flush({});
  });

  it('cria e inativa dependentes em rotas próprias do colaborador ativo', () => {
    const dependente = {
      nomeCompleto: 'Ana de Souza',
      cpf: '39053344705',
      dataNascimento: '2018-04-10',
      grauParentesco: 'FILHO_A' as const,
      incideIrrf: true,
      elegivelSalarioFamilia: true,
    };

    service.criarDependente(7, dependente).subscribe((response) => expect(response.id).toBe(22));
    const criacao = httpTesting.expectOne('/api/colaboradores/7/dependentes');
    expect(criacao.request.method).toBe('POST');
    criacao.flush({ ...dependente, id: 22, idade: 8 });

    service.inativarDependente(7, 22).subscribe();
    const inativacao = httpTesting.expectOne('/api/colaboradores/7/dependentes/22');
    expect(inativacao.request.method).toBe('DELETE');
    inativacao.flush(null);
  });

  it('lê o colaborador ativo no formato gravado pelo backend, com o contrato sem rubricas', () => {
    service.buscarAtivo(3).subscribe((colaborador) => {
      expect(colaborador.contrato.matricula).toBe('MAT-00000003');
      expect(colaborador.contrato.remuneracaoAtual).toBe(8500);
      expect(Object.keys(colaborador.contrato)).not.toContain('rubricas');
    });
    httpTesting.expectOne('/api/colaboradores/3').flush(colaboradorGravado);
  });
});
