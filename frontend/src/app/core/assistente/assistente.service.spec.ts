import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import Keycloak from 'keycloak-js';
import { AssistenteService } from './assistente.service';
import { AssistenteContextoService } from './assistente-contexto.service';
import { ContextoAssistente, RespostaAssistente } from './assistente.models';

describe('assistente: contexto e sessão em memória', () => {
  let service: AssistenteService, contexto: AssistenteContextoService, http: HttpTestingController;
  let conta: {
    subject: string;
    authenticated: boolean;
    resourceAccess: Record<string, { roles: string[] }>;
  };
  const resposta: RespostaAssistente = {
    tipo: 'EXPRESSAO',
    mensagem: 'Sugestão consultiva.',
    expressao: '#SALARIO_BASE * #FATOR',
    variaveis: ['SALARIO_BASE', 'FATOR'],
    avisos: ['Revise a regra'],
    pendencias: [],
  };
  let ctx: ContextoAssistente;
  beforeEach(() => {
    conta = {
      subject: 'conta-ficticia-a',
      authenticated: true,
      resourceAccess: { 'spring-backend': { roles: ['FUNCIONARIO_RH'] } },
    };
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: Keycloak, useValue: conta },
      ],
    });
    service = TestBed.inject(AssistenteService);
    contexto = TestBed.inject(AssistenteContextoService);
    http = TestBed.inject(HttpTestingController);
    ctx = { contratoId: 7, variavelAlvo: null };
    contexto.registrar({}, 'contrato-oficial:7', () => ctx);
    TestBed.tick();
  });
  afterEach(() => http.verify({ ignoreCancelled: true }));
  it('envia só o contrato e a variável alvo, nunca o catálogo, e limita o histórico', () => {
    expect(service.enviar('Sugira uma expressão')).toBe(true);
    const r = http.expectOne('/api/assistente/mensagens');
    expect(r.request.body.contexto).toEqual({ contratoId: 7, variavelAlvo: null });
    r.flush(resposta);
    service.enviar('Explique novamente');
    const segundo = http.expectOne('/api/assistente/mensagens');
    expect(segundo.request.body.historico).toHaveLength(2);
    segundo.flush(resposta);
    expect(service.historico()[1].resposta?.expressao).toBe('#SALARIO_BASE * #FATOR');
    service.historico.set(
      Array.from({ length: 24 }, () => ({ papel: 'user' as const, conteudo: 'Mensagem fictícia' })),
    );
    service.enviar('Mais uma mensagem');
    const terceiro = http.expectOne('/api/assistente/mensagens');
    expect(terceiro.request.body.historico).toHaveLength(12);
    terceiro.flush(resposta);
    expect(service.historico()).toHaveLength(24);
  });
  it('cancela chamada e apaga histórico ao trocar contrato', () => {
    service.enviar('Pergunta');
    const r = http.expectOne('/api/assistente/mensagens');
    contexto.registrar({}, 'contrato-oficial:8', () => ({ contratoId: 8, variavelAlvo: null }));
    TestBed.tick();
    expect(r.cancelled).toBe(true);
    expect(service.historico()).toEqual([]);
    expect(service.carregando()).toBe(false);
  });
  it('descarta resposta que chega depois da troca de conta e não reaproveita o contrato', () => {
    service.enviar('Pergunta');
    const r = http.expectOne('/api/assistente/mensagens');
    conta.subject = 'conta-ficticia-b';
    r.flush(resposta);
    expect(service.historico()).toEqual([]);
    expect(contexto.atual()).toEqual({ contratoId: null, variavelAlvo: null });
  });
  it('não promove o contrato de uma tela antiga quando ela registra nova seleção após troca de conta', () => {
    const tela = {};
    contexto.registrar(tela, 'antes', () => ctx);
    conta.subject = 'conta-ficticia-b';
    contexto.registrar(tela, 'depois', () => ctx);
    expect(contexto.atual().contratoId).toBeNull();
  });
  it('limpa e cancela em logout e evita chamadas simultâneas', () => {
    service.enviar('Pergunta');
    expect(service.enviar('Duplicada')).toBe(false);
    const r = http.expectOne('/api/assistente/mensagens');
    conta.authenticated = false;
    service.conferirSessao();
    expect(r.cancelled).toBe(true);
    expect(service.historico()).toEqual([]);
    expect(service.enviar('Outra pergunta')).toBe(false);
  });
  it('mostra a explicação como texto, sem extrair fórmula da mensagem', () => {
    service.enviar('Pergunta');
    http.expectOne('/api/assistente/mensagens').flush({
      ...resposta,
      tipo: 'EXPLICACAO',
      mensagem: 'Use #SALARIO_BASE * #FATOR',
      expressao: null,
      variaveis: [],
    });
    expect(service.historico()[1].resposta?.expressao).toBeNull();
  });
  it('mostra erro seguro sem ecoar resposta interna e permite nova tentativa', () => {
    service.enviar('Pergunta');
    http
      .expectOne('/api/assistente/mensagens')
      .flush({ detail: 'segredo-ficticio-interno' }, { status: 502, statusText: 'Bad Gateway' });
    expect(service.erro()).toContain('estruturada');
    expect(service.erro()).not.toContain('segredo-ficticio');
    expect(service.carregando()).toBe(false);
    expect(service.enviar('De novo')).toBe(true);
    http.expectOne('/api/assistente/mensagens').flush(resposta);
  });
  it('no 429 diferencia consulta em andamento de limite esgotado', () => {
    service.enviar('Pergunta');
    http.expectOne('/api/assistente/mensagens').flush(
      {
        detail:
          'Sua consulta anterior ainda está em andamento. Aguarde a resposta antes de enviar outra.',
      },
      { status: 429, statusText: 'Too Many Requests' },
    );
    expect(service.erro()).toContain('em andamento');
    service.enviar('Pergunta');
    http
      .expectOne('/api/assistente/mensagens')
      .flush(null, { status: 429, statusText: 'Too Many Requests' });
    expect(service.erro()).toContain('Limite de consultas');
  });
  it('bloqueia corpo excessivo antes do HTTP', () => {
    service.historico.set(
      Array.from({ length: 12 }, () => ({ papel: 'user' as const, conteudo: 'á'.repeat(4000) })),
    );
    expect(service.enviar('Pergunta')).toBe(false);
    expect(service.erro()).toContain('64 KiB');
    http.expectNone('/api/assistente/mensagens');
  });
  it('entrega uma cópia do contexto registrado', () => {
    contexto.atual().contratoId = 42;
    expect(ctx.contratoId).toBe(7);
  });
});
