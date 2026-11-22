import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import Aura from '@primeuix/themes/aura';
import { providePrimeNG } from 'primeng/config';

import { LogsComponent, PaginaEventosAuditoria, TAMANHO_PAGINA } from './logs';

// Formato de PaginaEventosAuditoriaResponse do backend.
function pagina(numero: number, totalPaginas: number): PaginaEventosAuditoria {
  return {
    itens: [
      {
        id: 7,
        ocorridoEm: '2026-11-21T13:00:00Z',
        atorId: 'sub-helena',
        nomeAtor: 'Helena Duarte Martins',
        acao: 'REABRIR_COMPETENCIA',
        entidade: 'StatusCompetenciaFluxoCalculo',
        entidadeId: 3,
        detalhe: 'Faltou o adicional noturno do Bruno.',
      },
      {
        id: 6,
        ocorridoEm: '2026-11-21T12:00:00Z',
        atorId: 'sistema',
        nomeAtor: null,
        acao: 'CALCULAR_UPLOAD',
        entidade: 'Upload',
        entidadeId: 5,
        detalhe: null,
      },
    ],
    pagina: numero,
    tamanho: TAMANHO_PAGINA,
    totalItens: totalPaginas * TAMANHO_PAGINA,
    totalPaginas,
  };
}

describe('LogsComponent', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [LogsComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        providePrimeNG({ theme: { preset: Aura } }),
      ],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('mostra o nome do ator, a operação e a justificativa, e pagina pela API', () => {
    const fixture = TestBed.createComponent(LogsComponent);
    const primeira = http.expectOne(
      (requisicao) =>
        requisicao.url === '/api/auditoria/eventos' && requisicao.params.get('pagina') === '0',
    );
    expect(primeira.request.params.get('tamanho')).toBe(String(TAMANHO_PAGINA));
    primeira.flush(pagina(0, 2));
    fixture.detectChanges();

    const texto = fixture.nativeElement.textContent as string;
    expect(texto).toContain('Helena Duarte Martins');
    expect(texto).toContain('Competência reaberta');
    expect(texto).toContain('Competência #3');
    expect(texto).toContain('Faltou o adicional noturno do Bruno.');
    expect(texto).toContain('sistema');
    expect(texto).toContain('Página 1 de 2');

    fixture.componentInstance.carregar(1);
    http.expectOne((requisicao) => requisicao.params.get('pagina') === '1').flush(pagina(1, 2));
    expect(fixture.componentInstance.pagina()?.pagina).toBe(1);
  });

  it('não expõe detalhes internos quando o acesso é negado', () => {
    const fixture = TestBed.createComponent(LogsComponent);
    http
      .expectOne((requisicao) => requisicao.url === '/api/auditoria/eventos')
      .flush(null, { status: 403, statusText: 'Forbidden' });

    expect(fixture.componentInstance.mensagemErro()).toBe(
      'Seu perfil não tem permissão para esta operação.',
    );
  });
});
