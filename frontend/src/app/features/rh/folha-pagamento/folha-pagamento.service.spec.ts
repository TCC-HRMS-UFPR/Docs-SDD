import { TestBed } from '@angular/core/testing';
import Keycloak from 'keycloak-js';
import { firstValueFrom } from 'rxjs';
import { FolhaPagamentoService } from './folha-pagamento.service';
import { FOLHA_DADOS, FolhaDados } from './folha-dados';
import { FLUXO_DEMONSTRACAO } from './motor-folha.models';

describe('FolhaPagamentoService — sessão demonstrativa', () => {
  let service: FolhaPagamentoService;
  let dados: FolhaDados;
  let keycloak: { subject: string; resourceAccess: Record<string, { roles: string[] }> };
  beforeEach(() => {
    keycloak = {
      subject: 'conta-ficticia',
      resourceAccess: { 'spring-backend': { roles: ['GESTOR_RH', 'FUNCIONARIO_RH'] } },
    };
    TestBed.configureTestingModule({ providers: [{ provide: Keycloak, useValue: keycloak }] });
    dados = TestBed.inject(FOLHA_DADOS);
    service = TestBed.inject(FolhaPagamentoService);
    service.selecionarModo('DEMONSTRACAO');
  });
  const aberta = () => dados.lerEstado().competencias.find((c) => c.status === 'ABERTA')!;
  const fechada = () => dados.lerEstado().competencias.find((c) => c.status === 'FECHADA')!;
  it('não acessa nem altera o armazenamento legado, inclusive ilegível', async () => {
    localStorage.setItem('volsung:folha-pagamento:v1', '{legado ilegível');
    const get = vi.spyOn(localStorage, 'getItem'),
      set = vi.spyOn(localStorage, 'setItem');
    await firstValueFrom(service.listarAnos());
    await firstValueFrom(service.recalcular(aberta().id));
    expect(get).not.toHaveBeenCalled();
    expect(set).not.toHaveBeenCalled();
    get.mockRestore();
    set.mockRestore();
    localStorage.clear();
  });
  it('mantém o modo API indisponível sem inventar chamadas ou fallback', async () => {
    service.voltarAEscolha();
    service.selecionarModo('API');
    await expect(firstValueFrom(service.listarAnos())).rejects.toThrow(
      'API de folha ainda não está definida',
    );
    expect(service.modo()).toBe('API');
  });
  it('não devolve referências mutáveis do adaptador', async () => {
    const competencias = await firstValueFrom(service.listarCompetencias(2026));
    competencias[0].status = 'PUBLICADA';
    expect((await firstValueFrom(service.buscarCompetencia(competencias[0].id))).status).toBe(
      'ABERTA',
    );
  });
  it('invalida totais e cálculo quando a jornada é substituída, sem calcular avos legais', async () => {
    const id = aberta().id;
    await firstValueFrom(service.recalcular(id));
    expect((await firstValueFrom(service.buscarCompetencia(id))).status).toBe('CALCULADA');
    await firstValueFrom(service.salvarEventos(id, dados.lerEstado().jornadas[id]));
    const resumo = await firstValueFrom(service.buscarResumoCalculo(id));
    expect(resumo.competencia.status).toBe('ABERTA');
    expect(resumo.contratos).toEqual([]);
    expect(resumo.competencia.totalBrutoLiquidado).toBe(0);
    expect(dados.lerEstado().competenciasComAvoDecimoTerceiro).toEqual({});
    expect((await firstValueFrom(service.listarUploads(id)))[0].origem).toBe('JORNADA');
  });
  it('rejeita uma carga inteira com matrícula repetida ou CPF divergente, sem expor CPF', async () => {
    const id = aberta().id,
      evento = dados.lerEstado().jornadas[id][0];
    const antes = dados.lerEstado();
    await expect(firstValueFrom(service.salvarEventos(id, [evento, evento]))).rejects.toThrow(
      'matrícula repetida',
    );
    await expect(
      firstValueFrom(service.salvarEventos(id, [{ ...evento, cpf: 'identificador-invalido' }])),
    ).rejects.toThrow('CPF não corresponde');
    expect(dados.lerEstado()).toEqual(antes);
  });
  it('bloqueia o fechamento antes de calcular e exige gestor', async () => {
    const id = aberta().id;
    await expect(firstValueFrom(service.fechar(id))).rejects.toThrow('Calcule e revise');
    await firstValueFrom(service.recalcular(id));
    keycloak.resourceAccess['spring-backend'].roles = ['FUNCIONARIO_RH'];
    await expect(firstValueFrom(service.fechar(id))).rejects.toThrow('Gestor de RH');
  });
  it('fecha, bloqueia entradas e reabre com justificativa, exigindo novo cálculo', async () => {
    const id = aberta().id;
    await firstValueFrom(service.recalcular(id));
    await firstValueFrom(service.fechar(id));
    await expect(firstValueFrom(service.salvarEntradas(id, []))).rejects.toThrow('bloqueada');
    await expect(firstValueFrom(service.reabrir(id, { justificativa: 'curta' }))).rejects.toThrow(
      '20 e 500',
    );
    const justificativa = 'Conferência extraordinária de entradas demonstrativas.';
    expect((await firstValueFrom(service.reabrir(id, { justificativa }))).status).toBe('ABERTA');
    expect((await firstValueFrom(service.buscarResumoCalculo(id))).contratos).toEqual([]);
    expect((await firstValueFrom(service.listarHistorico(id)))[0].justificativa).toBe(
      justificativa,
    );
  });
  it('permite recolher a competência publicada através da reabertura justificada', async () => {
    const id = dados.lerEstado().competencias.find((c) => c.status === 'PUBLICADA')!.id;
    await firstValueFrom(
      service.reabrir(id, { justificativa: 'Correção extraordinária da competência publicada.' }),
    );
    expect((await firstValueFrom(service.buscarCompetencia(id))).status).toBe('ABERTA');
  });
  it('preserva folhas encerradas ao editar rubrica e invalida as abertas vinculadas', async () => {
    const id = aberta().id,
      encerradaAntes = await firstValueFrom(service.buscarResumoCalculo(fechada().id));
    await firstValueFrom(service.recalcular(id));
    const rubrica = (await firstValueFrom(service.listarRubricas()))[0];
    await firstValueFrom(service.salvarRubrica({ ...rubrica, descricao: 'Descrição revisada' }));
    expect((await firstValueFrom(service.buscarResumoCalculo(id))).contratos).toEqual([]);
    expect(
      await firstValueFrom(service.buscarResumoCalculo(encerradaAntes.competencia.id)),
    ).toEqual(encerradaAntes);
  });
  it('valida entradas obrigatórias e mantém zero como valor informado', async () => {
    const fluxo = (await firstValueFrom(service.listarFluxos()))[0];
    fluxo.variaveis.find((v) => v.id === 'fator')!.flagObrigatoria = true;
    await firstValueFrom(service.salvarFluxo(fluxo));
    const matricula = dados.lerEstado().colaboradoresAtivos[0].matricula;
    const entrada = { matricula, contratoId: `demo-${matricula}`, valores: {} };
    await expect(firstValueFrom(service.salvarEntradas(aberta().id, [entrada]))).rejects.toThrow(
      'Fator de exemplo',
    );
    await firstValueFrom(
      service.salvarEntradas(aberta().id, [{ ...entrada, valores: { fator: 0 } }]),
    );
    expect((await firstValueFrom(service.listarEntradas(aberta().id)))[0].valores['fator']).toBe(0);
  });
  it('isola estados por fluxo e não calcula expressões cadastradas no navegador', async () => {
    const fluxo = {
      ...(await firstValueFrom(service.listarFluxos()))[0],
      nome: 'Outro fluxo',
      revisao: 0,
    };
    await firstValueFrom(service.salvarFluxo(fluxo));
    const competencia = await firstValueFrom(
      service.abrirCompetencia(2026, 10, 'ORDINARIA', fluxo.nome),
    );
    expect(
      (await firstValueFrom(service.listarCompetencias(2026, FLUXO_DEMONSTRACAO))).some(
        (c) => c.id === competencia.id,
      ),
    ).toBe(false);
    await expect(firstValueFrom(service.recalcular(competencia.id))).rejects.toThrow(
      'depende do backend',
    );
    await expect(
      firstValueFrom(service.abrirCompetencia(2026, 10, 'ORDINARIA', fluxo.nome)),
    ).rejects.toThrow('já está vinculado');
  });
  it('rejeita edição obsoleta do fluxo e reseta a sessão ao mudar de conta', async () => {
    const original = (await firstValueFrom(service.listarFluxos()))[0];
    await firstValueFrom(service.salvarFluxo({ ...original, habilitado: false }));
    await expect(firstValueFrom(service.salvarFluxo(original))).rejects.toThrow('fluxo mudou');
    keycloak.subject = 'outra-conta';
    await expect(firstValueFrom(service.listarFluxos())).rejects.toThrow('sessão mudou');
    expect(service.modo()).toBe('NAO_SELECIONADO');
    service.selecionarModo('DEMONSTRACAO');
    expect((await firstValueFrom(service.listarFluxos()))[0].habilitado).toBe(true);
  });
  it('preserva snapshots das cargas mesmo após novos valores e não permite mutação externa', async () => {
    const id = aberta().id,
      matricula = dados.lerEstado().colaboradoresAtivos[0].matricula;
    const entrada = { matricula, contratoId: `demo-${matricula}`, valores: { fator: 0.1 } };
    await firstValueFrom(service.salvarEntradas(id, [entrada]));
    await firstValueFrom(service.salvarEntradas(id, [{ ...entrada, valores: { fator: 0.2 } }]));
    const uploads = await firstValueFrom(service.listarUploads(id));
    expect(uploads[0].entradasColaborador[0].valores['fator']).toBe(0.1);
    expect(uploads[1].entradasColaborador[0].valores['fator']).toBe(0.2);
    uploads[0].entradasColaborador[0].valores['fator'] = 99;
    expect(
      (await firstValueFrom(service.listarUploads(id)))[0].entradasColaborador[0].valores['fator'],
    ).toBe(0.1);
  });
});
