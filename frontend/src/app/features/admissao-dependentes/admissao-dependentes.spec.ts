import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ActivatedRoute, Router, convertToParamMap, provideRouter } from '@angular/router';
import { providePrimeNG } from 'primeng/config';
import Aura from '@primeuix/themes/aura';
import { of } from 'rxjs';

import { AdmissaoDependentesComponent } from './admissao-dependentes';
import { AuthService } from '../../core/services/auth.service';

describe('AdmissaoDependentesComponent', () => {
  let component: AdmissaoDependentesComponent;
  let fixture: ComponentFixture<AdmissaoDependentesComponent>;
  let httpTesting: HttpTestingController;
  let router: Router;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AdmissaoDependentesComponent],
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

    fixture = TestBed.createComponent(AdmissaoDependentesComponent);
    component = fixture.componentInstance;
    httpTesting = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
    vi.spyOn(router, 'navigate').mockResolvedValue(true);
    fixture.detectChanges();
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('recupera a lista persistida e a substitui com CPFs normalizados', () => {
    carregarAdmissao(httpTesting);
    component.adicionarDependente();
    component.dependentes.at(0).setValue({
      nomeCompleto: 'Ana de Souza',
      cpf: '390.533.447-05',
      dataNascimento: '2018-04-10',
      grauParentesco: 'FILHO_A',
      incideIrrf: true,
      elegivelSalarioFamilia: true,
    });

    component.salvar();

    const request = httpTesting.expectOne('/api/admissoes/7/dependentes');
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({
      dependentes: [
        {
          nomeCompleto: 'Ana de Souza',
          cpf: '39053344705',
          dataNascimento: '2018-04-10',
          grauParentesco: 'FILHO_A',
          incideIrrf: true,
          elegivelSalarioFamilia: true,
        },
      ],
    });
    request.flush({ admissaoId: 7, status: 'ADMISSAO_EM_ANDAMENTO', dependentes: [] });

    expect(router.navigate).toHaveBeenCalledWith(['/rh/admissoes', 7, 'documentos']);
  });

  it('permite avançar sem dependentes, conforme o contrato do backend', () => {
    carregarAdmissao(httpTesting);

    component.salvar();

    const request = httpTesting.expectOne('/api/admissoes/7/dependentes');
    expect(request.request.body).toEqual({ dependentes: [] });
    request.flush({ admissaoId: 7, status: 'ADMISSAO_EM_ANDAMENTO', dependentes: [] });
  });

  it('rejeita data de nascimento futura e não libera salário-família', () => {
    carregarAdmissao(httpTesting);
    component.adicionarDependente();
    const dependente = component.dependentes.at(0);

    dependente.controls['dataNascimento'].setValue('2999-01-01');

    expect(dependente.controls['dataNascimento'].errors?.['dataInvalida']).toBe(true);
    expect(component.elegivelSalarioFamiliaPermitido(0)).toBe(false);
    expect(dependente.controls['elegivelSalarioFamilia'].disabled).toBe(true);
  });

  it('marca CPFs duplicados antes do envio', () => {
    carregarAdmissao(httpTesting);
    component.adicionarDependente();
    component.adicionarDependente();

    component.dependentes.at(0).controls['cpf'].setValue('39053344705');
    component.dependentes.at(1).controls['cpf'].setValue('390.533.447-05');

    expect(component.dependentes.at(0).controls['cpf'].errors?.['cpfDuplicado']).toBe(true);
    expect(component.dependentes.at(1).controls['cpf'].errors?.['cpfDuplicado']).toBe(true);
  });
});

function carregarAdmissao(httpTesting: HttpTestingController): void {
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
    contrato: null,
  });
}
