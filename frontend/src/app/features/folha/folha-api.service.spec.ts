import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { FolhaApiService } from './folha-api.service';
import { anoMes, lerAnoMes } from './folha-api.models';
import { competenciaOutubro, folhaCamila, upload, VARIAVEIS_SEED } from './folha-api.exemplos';

const BASE = '/api/fluxos-calculo/FOLHA_PAGAMENTO';
const OUTUBRO = { ano: 2026, mes: 'OUTUBRO' as const };

describe('FolhaApiService', () => {
  let service: FolhaApiService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(FolhaApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('usa o caminho AAAA-MM e o mês por nome no corpo', () => {
    expect(anoMes(OUTUBRO)).toBe('2026-10');
    expect(lerAnoMes('2026-03')).toEqual({ ano: 2026, mes: 'MARCO' });
    expect(lerAnoMes('2026-13')).toBeNull();
    expect(lerAnoMes('10-2026')).toBeNull();

    service.criarCompetencia({ ano: 2026, mes: 'DEZEMBRO' }).subscribe();
    const criacao = http.expectOne(`${BASE}/competencias`);
    expect(criacao.request.method).toBe('POST');
    expect(criacao.request.body).toEqual({ ano: 2026, mes: 'DEZEMBRO' });
    criacao.flush(competenciaOutubro({ mes: 'DEZEMBRO', status: 'ABERTA' }));

    let recebida = competenciaOutubro({ status: 'ABERTA' });
    service.buscarCompetencia(OUTUBRO).subscribe((resposta) => (recebida = resposta));
    http.expectOne(`${BASE}/competencias/2026-10`).flush(competenciaOutubro());
    expect(recebida.totalBrutoCalculado).toBe(67801.04);

    service.excluirCompetencia(OUTUBRO).subscribe();
    const exclusao = http.expectOne(`${BASE}/competencias/2026-10`);
    expect(exclusao.request.method).toBe('DELETE');
    exclusao.flush(null, { status: 204, statusText: 'No Content' });
  });

  it('envia o status desejado por PATCH e a justificativa só quando informada', () => {
    service.alterarStatus(OUTUBRO, 'PUBLICADA').subscribe();
    const publicar = http.expectOne(`${BASE}/competencias/2026-10`);
    expect(publicar.request.method).toBe('PATCH');
    expect(publicar.request.body).toEqual({ status: 'PUBLICADA' });
    publicar.flush(competenciaOutubro({ status: 'PUBLICADA' }));

    service.alterarStatus(OUTUBRO, 'CALCULADA', 'Faltou o adicional noturno do Bruno.').subscribe();
    const reabrir = http.expectOne(`${BASE}/competencias/2026-10`);
    expect(reabrir.request.body).toEqual({
      status: 'CALCULADA',
      justificativa: 'Faltou o adicional noturno do Bruno.',
    });
    reabrir.flush(competenciaOutubro({ status: 'CALCULADA' }));

    service.selecionarUpload(OUTUBRO, 4).subscribe();
    const selecionar = http.expectOne(`${BASE}/competencias/2026-10/upload-utilizado`);
    expect(selecionar.request.method).toBe('PUT');
    expect(selecionar.request.body).toEqual({ idUpload: 4 });
    selecionar.flush(competenciaOutubro({ status: 'CALCULADA' }));
  });

  it('envia o upload como lista JSON e lê uploads e folhas da competência', () => {
    const itens = [{ matricula: 'MAT-00000003', entradas: { HORAS_EXTRAS_50: 6, FALTAS_DIAS: 1 } }];
    service.enviarUpload(OUTUBRO, itens).subscribe();
    const envio = http.expectOne(`${BASE}/competencias/2026-10/uploads`);
    expect(envio.request.method).toBe('POST');
    expect(envio.request.body).toEqual(itens);
    envio.flush(upload(), { status: 201, statusText: 'Created' });

    service.buscarUpload(OUTUBRO, 5).subscribe();
    http
      .expectOne(`${BASE}/competencias/2026-10/uploads/5`)
      .flush({ upload: upload({ status: 'CALCULADO' }), entradasColaborador: itens });

    service
      .listarFolhas(OUTUBRO, 4)
      .subscribe((folhas) => expect(folhas[0].salarioLiquido).toBe(6609.66));
    http.expectOne(`${BASE}/competencias/2026-10/uploads/4/folhas`).flush([folhaCamila()]);

    service.buscarFolha(OUTUBRO, 4, 'MAT-00000003').subscribe();
    http
      .expectOne(`${BASE}/competencias/2026-10/uploads/4/folhas/MAT-00000003`)
      .flush(folhaCamila());
  });

  it('filtra variáveis por tipo e lê as folhas do próprio usuário sem enviar identificador', () => {
    service.listarVariaveis('ENTRADA').subscribe();
    const filtradas = http.expectOne(
      (requisicao) =>
        requisicao.url === `${BASE}/variaveis` && requisicao.params.get('tipo') === 'ENTRADA',
    );
    filtradas.flush(VARIAVEIS_SEED.filter((v) => v.tipo === 'ENTRADA'));

    service.listarMinhasCompetencias().subscribe();
    http.expectOne('/api/eu/minhas-folhas/competencias').flush([{ ano: 2026, mes: 'SETEMBRO' }]);

    service.buscarMinhasFolhas({ ano: 2026, mes: 'SETEMBRO' }).subscribe();
    http.expectOne('/api/eu/minhas-folhas/competencias/2026-09').flush([folhaCamila()]);
  });
});
