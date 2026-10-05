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
    rg: null,
    emailPessoal: 'maria.souza@example.com',
    telefone: null,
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

  it('atualiza os dados pessoais da admissão sem reenviar o CPF', () => {
    service
      .atualizarDadosPessoais(7, {
        nomeCompleto: 'Maria da Silva',
        dataNascimento: '1995-06-15',
        sexo: 'FEMININO',
        estadoCivil: 'CASADO',
        cep: '80010000',
        logradouro: 'Rua das Flores',
        numero: '55',
        complemento: null,
        bairro: 'Centro',
        cidade: 'Curitiba',
        uf: 'PR',
        rg: null,
        emailPessoal: 'maria.souza@example.com',
        telefone: null,
      })
      .subscribe((response) => expect(response.nomeCompleto).toBe('Maria da Silva'));

    const httpRequest = httpTesting.expectOne('/api/admissoes/7/dados-pessoais');
    expect(httpRequest.request.method).toBe('PUT');
    expect(httpRequest.request.body.cpf).toBeUndefined();
    httpRequest.flush({ ...admissaoEmAndamento(), nomeCompleto: 'Maria da Silva' });
  });

  it('busca o consolidado persistido de uma admissão', () => {
    service.buscar(7).subscribe((response) => {
      expect(response.id).toBe(7);
      expect(response.dependentes).toEqual([]);
    });

    const httpRequest = httpTesting.expectOne('/api/admissoes/7');
    expect(httpRequest.request.method).toBe('GET');
    httpRequest.flush(admissaoEmAndamento());
  });

  it('substitui a lista de dependentes pelo endpoint do segundo passo', () => {
    service
      .atualizarDependentes(7, {
        dependentes: [
          {
            nomeCompleto: 'Ana de Souza',
            cpf: '39053344705',
            dataNascimento: '2018-04-10',
            grauParentesco: 'FILHO_A',
            incideIrrf: true,
            elegivelSalarioFamilia: true,
          },
        ],
      })
      .subscribe((response) => expect(response.admissaoId).toBe(7));

    const httpRequest = httpTesting.expectOne('/api/admissoes/7/dependentes');
    expect(httpRequest.request.method).toBe('PUT');
    expect(httpRequest.request.body.dependentes).toHaveLength(1);
    httpRequest.flush({ admissaoId: 7, status: 'ADMISSAO_EM_ANDAMENTO', dependentes: [] });
  });

  it('envia o contrato e efetiva exclusivamente pelas operações da admissão', () => {
    service
      .atualizarContrato(7, {
        cargoId: 8,
        departamentoId: 9,
        jornadaTrabalhoId: 10,
        tipoContrato: 'CLT_PRAZO_INDETERMINADO',
        dataAdmissao: '2026-10-01',
        dataTerminoPrevista: null,
        remuneracaoAtual: 3500,
        clausulaAssecuratoria: false,
        rubricaIds: [],
      })
      .subscribe((response) => expect(response.id).toBe(12));

    const contratoRequest = httpTesting.expectOne('/api/admissoes/7/contrato');
    expect(contratoRequest.request.method).toBe('PUT');
    contratoRequest.flush({
      id: 12,
      matricula: null,
      tipoContrato: 'CLT_PRAZO_INDETERMINADO',
      dataAdmissao: '2026-10-01',
      dataTerminoPrevista: null,
      remuneracaoAtual: 3500,
      clausulaAssecuratoria: false,
      status: 'EM_ADMISSAO',
      cargoId: 8,
      departamentoId: 9,
      jornadaTrabalhoId: 10,
      rubricas: [],
    });

    service.efetivar(7).subscribe((response) => {
      expect(response.id).toBe(7);
      expect(response.matricula).toBe('MAT-00000012');
    });
    const efetivacaoRequest = httpTesting.expectOne('/api/admissoes/7/efetivacao');
    expect(efetivacaoRequest.request.method).toBe('POST');
    expect(efetivacaoRequest.request.body).toEqual({});
    efetivacaoRequest.flush({
      id: 7,
      status: 'ATIVO',
      contratoId: 12,
      matricula: 'MAT-00000012',
    });
  });

  it('envia anexos em multipart e baixa o binário pela API autenticada', () => {
    const arquivo = new File(['%PDF-1.7'], 'identidade.pdf', { type: 'application/pdf' });
    service.enviarDocumento(7, 'DOCUMENTO_IDENTIFICACAO', arquivo).subscribe((response) => {
      expect(response.id).toBe(21);
    });

    const upload = httpTesting.expectOne('/api/admissoes/7/documentos');
    expect(upload.request.method).toBe('POST');
    expect(upload.request.body.get('tipo')).toBe('DOCUMENTO_IDENTIFICACAO');
    const arquivoEnviado = upload.request.body.get('arquivo') as File;
    expect(arquivoEnviado).toBeInstanceOf(File);
    expect(arquivoEnviado.name).toBe('identidade.pdf');
    upload.flush({
      id: 21,
      tipo: 'DOCUMENTO_IDENTIFICACAO',
      nomeOriginal: 'identidade.pdf',
      tipoConteudo: 'application/pdf',
      tamanhoBytes: arquivo.size,
      enviadoEm: '2026-10-03T17:00:00Z',
      enviadoPor: 'rh.operacional',
    });

    service.baixarDocumento(7, 21).subscribe((conteudo) => expect(conteudo).toBeInstanceOf(Blob));
    const download = httpTesting.expectOne('/api/admissoes/7/documentos/21/download');
    expect(download.request.method).toBe('GET');
    expect(download.request.responseType).toBe('blob');
    download.flush(new Blob(['%PDF-1.7'], { type: 'application/pdf' }));
  });

  it('consulta os quatro catálogos necessários à montagem do contrato', () => {
    service.listarCargos().subscribe();
    service.listarDepartamentos().subscribe();
    service.listarJornadasTrabalho().subscribe();
    service.listarRubricas().subscribe();

    for (const endpoint of [
      '/api/cargos',
      '/api/departamentos',
      '/api/jornadas-trabalho',
      '/api/rubricas',
    ]) {
      const httpRequest = httpTesting.expectOne(endpoint);
      expect(httpRequest.request.method).toBe('GET');
      httpRequest.flush([]);
    }
  });
});

function admissaoEmAndamento() {
  return {
    id: 7,
    status: 'ADMISSAO_EM_ANDAMENTO',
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
    emailPessoal: 'maria.souza@example.com',
    dependentes: [],
    contrato: null,
  };
}
