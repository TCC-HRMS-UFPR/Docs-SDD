import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ActivatedRoute, Router, convertToParamMap, provideRouter } from '@angular/router';
import { providePrimeNG } from 'primeng/config';
import Aura from '@primeuix/themes/aura';
import { of } from 'rxjs';

import { AdmissaoContratoComponent } from './admissao-contrato';
import { AuthService } from '../../core/services/auth.service';
import admissaoGravada from '../../../testing/api/admissao-detalhe.json';

describe('AdmissaoContratoComponent', () => {
  let component: AdmissaoContratoComponent;
  let fixture: ComponentFixture<AdmissaoContratoComponent>;
  let httpTesting: HttpTestingController;
  let router: Router;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AdmissaoContratoComponent],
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

    fixture = TestBed.createComponent(AdmissaoContratoComponent);
    component = fixture.componentInstance;
    httpTesting = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
    vi.spyOn(router, 'navigate').mockResolvedValue(true);
    fixture.detectChanges();
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it.each([
    { dataAdmissao: '2026-02-30', remuneracaoAtual: 3500 },
    { dataAdmissao: '1995-06-15', remuneracaoAtual: 3500 },
    { dataAdmissao: '2026-10-01', remuneracaoAtual: 3500.001 },
    { dataAdmissao: '2026-10-01', remuneracaoAtual: NaN },
  ])('bloqueia datas ou valores inconsistentes antes de chamar a API: %j', (entrada) => {
    carregarFormulario(httpTesting);
    component.form.patchValue({
      cargoId: 8,
      departamentoId: 9,
      jornadaTrabalhoId: 10,
      tipoContrato: 'CLT_PRAZO_INDETERMINADO',
      ...entrada,
    });
    component.salvar();
    httpTesting.expectNone('/api/admissoes/7/contrato');
    expect(router.navigate).not.toHaveBeenCalled();
  });

  it('envia apenas valores contratuais válidos ao avançar para a revisão', () => {
    carregarFormulario(httpTesting);
    component.form.setValue({
      cargoId: 8,
      departamentoId: 9,
      jornadaTrabalhoId: 10,
      tipoContrato: 'CLT_PRAZO_INDETERMINADO',
      dataAdmissao: '2026-10-01',
      dataTerminoPrevista: '',
      remuneracaoAtual: 3500,
      clausulaAssecuratoria: false,
    });

    component.salvar();

    const request = httpTesting.expectOne('/api/admissoes/7/contrato');
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({
      cargoId: 8,
      departamentoId: 9,
      jornadaTrabalhoId: 10,
      tipoContrato: 'CLT_PRAZO_INDETERMINADO',
      dataAdmissao: '2026-10-01',
      dataTerminoPrevista: null,
      remuneracaoAtual: 3500,
      clausulaAssecuratoria: false,
    });
    request.flush({ id: 12 });

    expect(router.navigate).toHaveBeenCalledWith(['/rh/admissoes', 7, 'revisao']);
  });

  it('preenche um contrato salvo no formato atual da API, sem rubricas', () => {
    // Resposta gravada pelo backend (ExemplosApiFrontendMvcTest): se o componente voltar a ler um campo que a
    // API não devolve, como as rubricas removidas no PR #41, este teste falha.
    carregarFormulario(
      httpTesting,
      structuredClone(admissaoGravada) as unknown as ReturnType<typeof admissaoEmAndamento>,
    );

    expect(component.erro()).toBe('');
    expect(component.form.getRawValue()).toEqual({
      cargoId: 8,
      departamentoId: 9,
      jornadaTrabalhoId: 10,
      tipoContrato: 'CLT_PRAZO_INDETERMINADO',
      dataAdmissao: '2026-10-01',
      dataTerminoPrevista: '',
      remuneracaoAtual: 3500,
      clausulaAssecuratoria: false,
    });
  });
});

function carregarFormulario(
  httpTesting: HttpTestingController,
  admissao: ReturnType<typeof admissaoEmAndamento> = admissaoEmAndamento(),
): void {
  httpTesting.expectOne('/api/admissoes/7').flush(admissao);
  httpTesting.expectOne('/api/cargos').flush([
    {
      id: 8,
      titulo: 'Pessoa Desenvolvedora',
      cbo: '3171-05',
      pisoSalarial: 3000,
      tetoSalarial: 5000,
      ativo: true,
    },
  ]);
  httpTesting.expectOne('/api/departamentos').flush([
    {
      id: 9,
      nomeDepartamento: 'Tecnologia',
      centroCusto: 'TI',
      estabelecimentoId: 1,
      departamentoPaiId: null,
      gestorResponsavelId: null,
    },
  ]);
  httpTesting
    .expectOne('/api/jornadas-trabalho')
    .flush([{ id: 10, descricao: '44 horas', horasSemanais: 44, horasMensais: 220, ativo: true }]);
}

function admissaoEmAndamento(contrato: Record<string, unknown> | null = null) {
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
    contrato,
  };
}
