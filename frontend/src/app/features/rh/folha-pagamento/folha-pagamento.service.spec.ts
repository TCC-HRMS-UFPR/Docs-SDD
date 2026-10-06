import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { EventoJornada, FolhaLocalState } from './folha-pagamento.models';
import { FolhaPagamentoService } from './folha-pagamento.service';

const STORAGE_KEY = 'volsung:folha-pagamento:v1';

describe('FolhaPagamentoService', () => {
  let service: FolhaPagamentoService;
  let http: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(FolhaPagamentoService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
    localStorage.clear();
  });

  it('usa dados locais quando a API ainda não possui o endpoint', () => {
    let anos: number[] = [];
    service.listarAnos().subscribe((resultado) => (anos = resultado));

    http.expectOne('/api/folha/competencias/anos').flush(null, {
      status: 404,
      statusText: 'Not Found',
    });

    expect(anos.length).toBeGreaterThan(0);
    expect(localStorage.getItem(STORAGE_KEY)).not.toBeNull();
  });

  it('não mascara erros reais da API com o fallback local', () => {
    let status = 0;
    service.listarAnos().subscribe({
      error: (error: { status: number }) => (status = error.status),
    });

    http.expectOne('/api/folha/competencias/anos').flush(null, {
      status: 500,
      statusText: 'Internal Server Error',
    });

    expect(status).toBe(500);
  });

  it('interrompe a prévia e informa a linha de uma matrícula inexistente', () => {
    const estado = estadoLocal();
    const competencia = estado.competencias.find((item) => item.status === 'EM_ABERTO');
    const evento: EventoJornada = {
      linhaOrigem: 42,
      matricula: '99954',
      cpf: '000.000.000-00',
      colaborador: 'Pessoa não cadastrada',
      departamento: 'RH',
      horasNormais: 176,
      horasExtras50: 0,
      horasExtras100: 0,
      faltasJustificadas: 0,
      faltasNaoJustificadas: 0,
      dsr: 0,
      adicionalNoturno: 0,
    };
    let mensagem = '';

    service.validarPrevia(competencia!.id, [evento]).subscribe({
      error: (error: Error) => (mensagem = error.message),
    });
    http
      .expectOne(`/api/folha/competencias/${competencia!.id}/jornadas/validar`)
      .flush(null, { status: 404, statusText: 'Not Found' });

    expect(mensagem).toBe('Erro na linha 42: Matrícula 99954 não localizada na base de dados.');
  });

  it('registra justificativa ao reabrir uma competência fechada', () => {
    const estado = estadoLocal();
    const competencia = estado.competencias.find((item) => item.status === 'FECHADA');
    const justificativa = 'Correção extraordinária de jornada importada.';

    service.reabrir(competencia!.id, { justificativa }).subscribe();
    http
      .expectOne(`/api/folha/competencias/${competencia!.id}/reabrir`)
      .flush(null, { status: 404, statusText: 'Not Found' });

    const atualizado = estadoLocal();
    expect(atualizado.competencias.find((item) => item.id === competencia!.id)?.status).toBe(
      'EM_ABERTO',
    );
    expect(atualizado.reaberturas.at(-1)?.justificativa).toBe(justificativa);
  });

  it('registra o avo de décimo terceiro ao consolidar pelo menos 15 dias trabalhados', () => {
    const estado = estadoLocal();
    const competencia = estado.competencias.find((item) => item.status === 'EM_ABERTO');
    const evento = estado.jornadas[String(competencia!.id)][0];

    service.salvarEventos(competencia!.id, [evento]).subscribe();
    http
      .expectOne(`/api/folha/competencias/${competencia!.id}/jornadas`)
      .flush(null, { status: 404, statusText: 'Not Found' });

    const atualizado = estadoLocal();
    expect(atualizado.competenciasComAvoDecimoTerceiro[evento.matricula]).toContain(
      competencia!.id,
    );
  });

  function estadoLocal(): FolhaLocalState {
    return JSON.parse(localStorage.getItem(STORAGE_KEY)!) as FolhaLocalState;
  }
});
