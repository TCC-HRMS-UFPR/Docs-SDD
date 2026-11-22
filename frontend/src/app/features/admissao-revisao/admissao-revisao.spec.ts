import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { providePrimeNG } from 'primeng/config';
import Aura from '@primeuix/themes/aura';
import { of } from 'rxjs';

import { AdmissaoRevisaoComponent } from './admissao-revisao';
import { AuthService } from '../../core/services/auth.service';

describe('AdmissaoRevisaoComponent', () => {
  let component: AdmissaoRevisaoComponent;
  let fixture: ComponentFixture<AdmissaoRevisaoComponent>;
  let httpTesting: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AdmissaoRevisaoComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        providePrimeNG({ theme: { preset: Aura } }),
        provideRouter([]),
        {
          provide: AuthService,
          useValue: { role$: of(''), perfisEfetivos$: of([]), logout: vi.fn() },
        },
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap({ id: '7' }) } },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(AdmissaoRevisaoComponent);
    component = fixture.componentInstance;
    httpTesting = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('efetiva uma única vez sem receber a senha temporária na interface', () => {
    carregarRevisao(httpTesting);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Documento de identificação');
    expect(fixture.nativeElement.textContent).toContain('CLT por prazo indeterminado');

    component.efetivar();

    const request = httpTesting.expectOne('/api/admissoes/7/efetivacao');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({});
    request.flush({
      id: 7,
      status: 'ATIVO',
      contratoId: 12,
      matricula: 'MAT-00000012',
    });

    expect(component.efetivada()).toEqual({
      id: 7,
      status: 'ATIVO',
      contratoId: 12,
      matricula: 'MAT-00000012',
    });

    component.efetivar();
    httpTesting.expectNone('/api/admissoes/7/efetivacao');
  });
});

function carregarRevisao(httpTesting: HttpTestingController): void {
  httpTesting.expectOne('/api/admissoes/7').flush({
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
    contrato: {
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
    },
  });
  httpTesting.expectOne('/api/cargos').flush([]);
  httpTesting.expectOne('/api/departamentos').flush([]);
  httpTesting.expectOne('/api/jornadas-trabalho').flush([]);
  httpTesting.expectOne('/api/admissoes/7/documentos').flush([
    {
      id: 3,
      tipo: 'DOCUMENTO_IDENTIFICACAO',
      nomeOriginal: 'rg.pdf',
      tipoConteudo: 'application/pdf',
      tamanhoBytes: 612,
      enviadoEm: '2026-11-22T11:01:00-03:00',
      enviadoPor: 'rh',
    },
  ]);
}
