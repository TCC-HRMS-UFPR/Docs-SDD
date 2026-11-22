import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import Aura from '@primeuix/themes/aura';
import { providePrimeNG } from 'primeng/config';

import { ConfiguracaoFolhaContratoComponent } from './configuracao-folha-contrato';
import { ConfiguracaoFolhaContratoResponse } from './configuracao-folha-contrato.service';
import { VariavelResponse } from './folha-api.models';
import { problema } from './folha-api.exemplos';

const BASE = '/api/colaboradores/3/contrato/configuracao-folha';

// Formato de ConfiguracaoFolhaContratoResponse (exemplo do contrato da Camila no seed).
function configuracao(): ConfiguracaoFolhaContratoResponse {
  return {
    matricula: 'MAT-00000003',
    entradasContratuais: [
      { id: 3, idVariavel: 2, nomeVariavel: 'DEPENDENTES_IRRF', valor: 1 },
      { id: 9, idVariavel: 3, nomeVariavel: 'AUXILIO_EDUCACAO', valor: 350 },
    ],
    associacoesCalculo: [{ id: 4, idCalculo: 7, nomeCalculo: 'INSALUBRIDADE' }],
  };
}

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
    id: 2,
    nome: 'DEPENDENTES_IRRF',
    tipo: 'CONTRATUAL',
    tipoRubrica: null,
    flagObrigatoria: false,
    expressao: null,
  },
  {
    id: 3,
    nome: 'AUXILIO_EDUCACAO',
    tipo: 'CONTRATUAL',
    tipoRubrica: 'PROVENTO',
    flagObrigatoria: false,
    expressao: null,
  },
  {
    id: 19,
    nome: 'HORAS_MENSAIS',
    tipo: 'CONTRATUAL',
    tipoRubrica: null,
    flagObrigatoria: false,
    expressao: null,
  },
  {
    id: 7,
    nome: 'INSALUBRIDADE',
    tipo: 'CALCULO_CONTRATUAL',
    tipoRubrica: 'PROVENTO',
    flagObrigatoria: false,
    expressao: '1518 * 0.2',
  },
  {
    id: 8,
    nome: 'VALE_TRANSPORTE',
    tipo: 'CALCULO_CONTRATUAL',
    tipoRubrica: 'DESCONTO',
    flagObrigatoria: false,
    expressao: '#SALARIO * 0.06',
  },
];

describe('ConfiguracaoFolhaContratoComponent', () => {
  let fixture: ComponentFixture<ConfiguracaoFolhaContratoComponent>;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [ConfiguracaoFolhaContratoComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        providePrimeNG({ theme: { preset: Aura } }),
      ],
    });
    fixture = TestBed.createComponent(ConfiguracaoFolhaContratoComponent);
    fixture.componentRef.setInput('colaboradorId', 3);
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
    responderCarga();
  });

  afterEach(() => http.verify());

  function responderCarga(): void {
    http.expectOne(BASE).flush(configuracao());
    http.expectOne('/api/fluxos-calculo/FOLHA_PAGAMENTO/variaveis').flush(VARIAVEIS);
    fixture.detectChanges();
  }

  it('destaca a variável CONTRATUAL sem valor, sem contar a remuneração', () => {
    const componente = fixture.componentInstance;

    expect(componente.semValor().map((v) => v.nome)).toEqual(['HORAS_MENSAIS']);
    expect(componente.calculosDisponiveis()).toEqual([{ label: 'Vale transporte', value: 8 }]);
    expect(fixture.nativeElement.textContent).toContain(
      'os cálculos que dependem dele não são feitos',
    );
  });

  it('preenche a variável faltante com 0 e recarrega', () => {
    const componente = fixture.componentInstance;

    componente.adicionar(componente.semValor()[0], 0);
    const inclusao = http.expectOne(`${BASE}/entradas-contratuais`);
    expect(inclusao.request.method).toBe('POST');
    expect(inclusao.request.body).toEqual({ idVariavel: 19, valor: 0 });
    inclusao.flush({ id: 20, idVariavel: 19, nomeVariavel: 'HORAS_MENSAIS', valor: 0 });
    responderCarga();

    expect(componente.mensagemSucesso()).toContain('Horas mensais');
  });

  it('altera um valor pelo PATCH e associa um cálculo pelo id', () => {
    const componente = fixture.componentInstance;

    componente.alterar(9, 'AUXILIO_EDUCACAO', 400);
    const alteracao = http.expectOne(`${BASE}/entradas-contratuais/9`);
    expect(alteracao.request.method).toBe('PATCH');
    expect(alteracao.request.body).toEqual({ valor: 400 });
    // Já usado em cálculo: o backend cria outra linha e devolve outro id.
    alteracao.flush({ id: 21, idVariavel: 3, nomeVariavel: 'AUXILIO_EDUCACAO', valor: 400 });
    responderCarga();

    componente.calculoSelecionado = 8;
    componente.associar();
    const associacao = http.expectOne(`${BASE}/associacoes-calculo`);
    expect(associacao.request.body).toEqual({ idCalculo: 8 });
    associacao.flush({ id: 5, idCalculo: 8, nomeCalculo: 'VALE_TRANSPORTE' });
    responderCarga();
  });

  it('mostra a recusa do backend e não aceita valor negativo', () => {
    const componente = fixture.componentInstance;

    componente.adicionar(componente.semValor()[0], -1);
    expect(componente.mensagemErro()).toContain('maior ou igual a zero');

    componente.removerAssociacao(4, 'INSALUBRIDADE');
    http
      .expectOne(`${BASE}/associacoes-calculo/4`)
      .flush(problema('O contrato está ENCERRADO e não aceita mudanças.'), {
        status: 409,
        statusText: 'Conflict',
      });
    expect(componente.mensagemErro()).toBe('O contrato está ENCERRADO e não aceita mudanças.');
  });
});
