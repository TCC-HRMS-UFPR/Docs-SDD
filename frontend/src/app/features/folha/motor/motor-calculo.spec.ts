import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Component, input, output } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import Aura from '@primeuix/themes/aura';
import { providePrimeNG } from 'primeng/config';

import { AuthService } from '../../../core/services/auth.service';
import { VariavelResponse } from '../folha-api.models';
import { problema } from '../folha-api.exemplos';
import { lerExpressaoTabela } from './expressao-tabela';
import { MotorCalculoComponent } from './motor-calculo';
import { MotorGrafoComponent } from './motor-grafo';

// O grafo (Foblex) depende de ResizeObserver, ausente no jsdom; aqui basta um substituto vazio.
@Component({ selector: 'app-motor-grafo', template: '' })
class GrafoVazioComponent {
  readonly variaveis = input<VariavelResponse[]>([]);
  readonly selecionada = input<string | null>(null);
  readonly selecionar = output<string>();
}

const VARIAVEIS_URL = '/api/fluxos-calculo/FOLHA_PAGAMENTO/variaveis';
const INSS =
  '#CONTRIBUI_INSS * (#BASE_INSS <= 1621.00 ? #BASE_INSS * 0.075 : (#BASE_INSS <= 2902.84 ? #BASE_INSS * 0.09 - 24.315 : (#BASE_INSS <= 4354.27 ? #BASE_INSS * 0.12 - 111.4002 : (#BASE_INSS <= 8475.55 ? #BASE_INSS * 0.14 - 198.4856 : 988.0914))))';

// Formato de VariavelResponse, com parte das variáveis do seed.
const VARIAVEIS: VariavelResponse[] = [
  {
    id: 1,
    nome: 'REMUNERACAO',
    tipo: 'CONTRATUAL',
    tipoRubrica: null,
    flagObrigatoria: false,
    expressao: null,
  },
  {
    id: 4,
    nome: 'HORAS_EXTRAS_50',
    tipo: 'ENTRADA',
    tipoRubrica: null,
    flagObrigatoria: true,
    expressao: null,
  },
  {
    id: 13,
    nome: 'BASE_INSS',
    tipo: 'CALCULO',
    tipoRubrica: null,
    flagObrigatoria: false,
    expressao: '#REMUNERACAO + #HORAS_EXTRAS_50',
  },
  {
    id: 14,
    nome: 'INSS',
    tipo: 'CALCULO',
    tipoRubrica: 'DESCONTO',
    flagObrigatoria: false,
    expressao: INSS,
  },
  {
    id: 22,
    nome: 'CONTRIBUI_INSS',
    tipo: 'CONTRATUAL',
    tipoRubrica: null,
    flagObrigatoria: false,
    expressao: null,
  },
];

function montar(gestorRh: boolean): {
  fixture: ComponentFixture<MotorCalculoComponent>;
  http: HttpTestingController;
} {
  TestBed.configureTestingModule({
    imports: [MotorCalculoComponent],
    providers: [
      provideHttpClient(),
      provideHttpClientTesting(),
      providePrimeNG({ theme: { preset: Aura } }),
      { provide: AuthService, useValue: { hasAnyRole: () => gestorRh } },
    ],
  });
  TestBed.overrideComponent(MotorCalculoComponent, {
    remove: { imports: [MotorGrafoComponent] },
    add: { imports: [GrafoVazioComponent] },
  });
  const fixture = TestBed.createComponent(MotorCalculoComponent);
  const http = TestBed.inject(HttpTestingController);
  http.expectOne(VARIAVEIS_URL).flush(VARIAVEIS);
  fixture.detectChanges();
  return { fixture, http };
}

describe('MotorCalculoComponent', () => {
  afterEach(() => TestBed.inject(HttpTestingController).verify());

  it('reabre a tabela do INSS como tabela e a salva no mesmo formato', () => {
    const { fixture, http } = montar(true);
    const componente = fixture.componentInstance;

    componente.abrirEdicao(VARIAVEIS[3]);
    expect(componente.modoTabela()).toBe(true);
    expect(componente.tabelaBase).toBe('BASE_INSS');
    expect(componente.tabelaFator).toBe('CONTRIBUI_INSS');
    expect(componente.faixas.map((f) => f.percentual)).toEqual([7.5, 9, 12, 14, null]);

    componente.salvar();
    const edicao = http.expectOne(`${VARIAVEIS_URL}/14`);
    expect(edicao.request.method).toBe('PUT');
    expect(lerExpressaoTabela(edicao.request.body.expressao)).toEqual(lerExpressaoTabela(INSS));
    expect(edicao.request.body).toEqual(
      expect.objectContaining({
        nome: 'INSS',
        tipo: 'CALCULO',
        tipoRubrica: 'DESCONTO',
        flagObrigatoria: false,
      }),
    );
    edicao.flush(VARIAVEIS[3]);
    http.expectOne(VARIAVEIS_URL).flush(VARIAVEIS);
  });

  it('monta uma tabela nova e mostra o erro de validação do backend no diálogo', () => {
    const { fixture, http } = montar(true);
    const componente = fixture.componentInstance;

    componente.abrirCriacao();
    componente.form.patchValue({ nome: 'BONUS', tipo: 'CALCULO', tipoRubrica: 'PROVENTO' });
    componente.alternarModoTabela();
    componente.tabelaBase = 'BASE_INSS';
    componente.faixas[0] = {
      limite: 3000,
      tipo: 'FIXO',
      percentual: null,
      deducao: null,
      valor: 0,
    };
    componente.faixas[1] = {
      limite: null,
      tipo: 'PERCENTUAL',
      percentual: 14,
      deducao: 0,
      valor: null,
    };
    componente.salvar();

    const criacao = http.expectOne(VARIAVEIS_URL);
    expect(criacao.request.method).toBe('POST');
    expect(criacao.request.body.expressao).toBe('#BASE_INSS <= 3000 ? 0 : #BASE_INSS * 0.14');
    criacao.flush(
      problema(
        'A configuração tem um ciclo: BONUS -> BASE_INSS -> BONUS.',
        'Configuração de cálculo inválida',
      ),
      {
        status: 422,
        statusText: 'Unprocessable Content',
      },
    );

    expect(componente.dialogo()).toBe(true);
    expect(componente.erroDialogo()).toBe(
      'A configuração tem um ciclo: BONUS -> BASE_INSS -> BONUS.',
    );
  });

  it('recusa no cliente uma tabela com limites fora de ordem, sem chamar a API', () => {
    const { fixture } = montar(true);
    const componente = fixture.componentInstance;

    componente.abrirEdicao(VARIAVEIS[3]);
    componente.faixas[1].limite = 1000;
    componente.salvar();

    expect(componente.erroTabela()).toContain('maior que o da faixa 1');
  });

  it('renomeia pelo PUT e recarrega a lista para mostrar as fórmulas atualizadas', () => {
    const { fixture, http } = montar(true);
    const componente = fixture.componentInstance;

    componente.abrirEdicao(VARIAVEIS[2]);
    componente.form.patchValue({ nome: 'BASE_PREVIDENCIA' });
    componente.salvar();
    const renomear = http.expectOne(`${VARIAVEIS_URL}/13`);
    expect(renomear.request.body).toEqual({
      nome: 'BASE_PREVIDENCIA',
      tipo: 'CALCULO',
      tipoRubrica: null,
      flagObrigatoria: false,
      expressao: '#REMUNERACAO + #HORAS_EXTRAS_50',
    });
    renomear.flush({ ...VARIAVEIS[2], nome: 'BASE_PREVIDENCIA' });
    http.expectOne(VARIAVEIS_URL).flush(VARIAVEIS);
    expect(componente.mensagemSucesso()).toBe('BASE_PREVIDENCIA atualizada.');
  });

  it('alterna a obrigatoriedade e exclui com a recusa do backend quando há dependentes', () => {
    const { fixture, http } = montar(true);
    const componente = fixture.componentInstance;

    componente.alternarObrigatoriedade(VARIAVEIS[1]);
    const patch = http.expectOne(`${VARIAVEIS_URL}/4/obrigatoriedade`);
    expect(patch.request.method).toBe('PATCH');
    patch.flush({ ...VARIAVEIS[1], flagObrigatoria: false });
    http.expectOne(VARIAVEIS_URL).flush(VARIAVEIS);

    componente.paraExcluir.set(VARIAVEIS[2]);
    componente.excluir();
    http
      .expectOne(`${VARIAVEIS_URL}/13`)
      .flush(problema('BASE_INSS é usada por INSS.'), { status: 409, statusText: 'Conflict' });
    expect(componente.mensagemErro()).toBe('BASE_INSS é usada por INSS.');
  });

  it('não mostra ações de escrita a quem não é Gestor de RH', () => {
    const { fixture } = montar(false);
    const elemento = fixture.nativeElement as HTMLElement;

    expect(elemento.textContent).not.toContain('Nova variável');
    expect(elemento.querySelector('[aria-label^="Editar"]')).toBeNull();
    expect(elemento.querySelector('[aria-label^="Excluir"]')).toBeNull();
  });
});
