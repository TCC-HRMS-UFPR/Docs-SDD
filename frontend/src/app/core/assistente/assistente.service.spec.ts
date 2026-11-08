import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import Keycloak from 'keycloak-js';
import { AssistenteService } from './assistente.service';
import { AssistenteContextoService, contextoMotor } from './assistente-contexto.service';
import { ContextoAssistente, RespostaAssistente } from './assistente.models';
import { FOLHA_DADOS } from '../../features/rh/folha-pagamento/folha-dados';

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
    expressao: 'salario_base * fator',
    variaveis: ['salario_base', 'fator'],
    avisos: ['Revise a regra'],
    pendencias: [],
    spel: '(#salario_base * #fator)',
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
    ctx = {
      origem: 'DEMONSTRACAO',
      contratoId: null,
      variavelAlvo: null,
      rubricas: [],
      variaveis: [
        { id: 'salario_base', tipo: 'CONTRATUAL', expressao: '', valor: 3000 },
        { id: 'fator', tipo: 'ENTRADA', expressao: '', valor: 0.1 },
      ],
    };
    contexto.registrar({}, 'contrato-demo-a', () => ctx);
    TestBed.tick();
  });
  afterEach(() => http.verify({ ignoreCancelled: true }));
  it('envia catálogo atualizado em cada mensagem, usa DTO e limita histórico', () => {
    expect(service.enviar('Sugira uma expressão')).toBe(true);
    const r = http.expectOne('/api/assistente/mensagens');
    expect(r.request.body.contexto.variaveis[1].valor).toBe(0.1);
    r.flush(resposta);
    ctx.variaveis[1].valor = 0.25;
    service.enviar('Explique novamente');
    const segundo = http.expectOne('/api/assistente/mensagens');
    expect(segundo.request.body.contexto.variaveis[1].valor).toBe(0.25);
    expect(segundo.request.body.historico).toHaveLength(2);
    segundo.flush(resposta);
    expect(service.historico()[1].resposta?.expressao).toBe('salario_base * fator');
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
    contexto.registrar({}, 'contrato-demo-b', () => ctx);
    TestBed.tick();
    expect(r.cancelled).toBe(true);
    expect(service.historico()).toEqual([]);
    expect(service.carregando()).toBe(false);
  });
  it('descarta resposta antiga e não reutiliza catálogo de outra conta', () => {
    service.enviar('Pergunta');
    const r = http.expectOne('/api/assistente/mensagens');
    conta.subject = 'conta-ficticia-b';
    r.flush(resposta);
    expect(service.historico()).toEqual([]);
    expect(contexto.atual().variaveis).toEqual([]);
    expect(contexto.atual().origem).toBe('SERVIDOR');
  });
  it('não promove o catálogo de uma tela antiga quando ela registra nova seleção após troca de conta', () => {
    const tela = {};
    contexto.registrar(tela, 'antes', () => ctx);
    conta.subject = 'conta-ficticia-b';
    contexto.registrar(tela, 'depois', () => ctx);
    expect(contexto.atual().variaveis).toEqual([]);
    expect(contexto.atual().origem).toBe('SERVIDOR');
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
  it('não extrai fórmulas de texto livre e rejeita referência inválida no DTO', () => {
    service.enviar('Pergunta');
    http.expectOne('/api/assistente/mensagens').flush({
      ...resposta,
      tipo: 'EXPLICACAO',
      mensagem: 'Use salario_base * fator',
      expressao: null,
      variaveis: [],
      spel: null,
    });
    expect(service.historico()[1].resposta?.expressao).toBeNull();
    service.enviar('Outra');
    http
      .expectOne('/api/assistente/mensagens')
      .flush({ ...resposta, expressao: 'T(java.lang.Runtime)' });
    expect(service.erro()).toContain('Resposta inválida');
    expect(service.historico()).toHaveLength(3);
  });
  it('mostra erro seguro sem ecoar resposta interna e permite nova tentativa', () => {
    service.enviar('Pergunta');
    http
      .expectOne('/api/assistente/mensagens')
      .flush({ detail: 'segredo-ficticio-interno' }, { status: 502, statusText: 'Bad Gateway' });
    expect(service.erro()).toContain('estruturada');
    expect(service.erro()).not.toContain('segredo-ficticio');
    expect(service.carregando()).toBe(false);
  });
  it('bloqueia expressão inválida e corpo excessivo antes do HTTP', () => {
    ctx.variaveis[1].expressao = 'eval(1)';
    expect(service.enviar('Pergunta')).toBe(false);
    ctx.variaveis[1].expressao = '';
    service.historico.set(
      Array.from({ length: 12 }, () => ({ papel: 'user' as const, conteudo: 'á'.repeat(4000) })),
    );
    expect(service.enviar('Pergunta')).toBe(false);
    expect(service.erro()).toContain('64 KiB');
    http.expectNone('/api/assistente/mensagens');
  });
  it('projeta demonstração sem nome, matrícula ou CPF e não permite mutar origem', () => {
    const dados = TestBed.inject(FOLHA_DADOS);
    const fluxo = dados.listarFluxos()[0];
    const r = contextoMotor(fluxo, dados.listarRubricas(), { salario_base: 3000 });
    const json = JSON.stringify(r);
    expect(json).not.toContain('cpf');
    expect(json).not.toContain('matricula');
    expect(json).not.toContain('nome');
    contexto.registrar({}, 'teste', () => r);
    contexto.atual().variaveis[0].valor = 42;
    expect(r.variaveis[0].valor).toBe(3000);
  });
});
