import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { providePrimeNG } from 'primeng/config';
import Aura from '@primeuix/themes/aura';

import { AdmissaoDadosPessoaisComponent } from './admissao-dados-pessoais';

describe('AdmissaoDadosPessoaisComponent', () => {
  let component: AdmissaoDadosPessoaisComponent;
  let fixture: ComponentFixture<AdmissaoDadosPessoaisComponent>;
  let httpTesting: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AdmissaoDadosPessoaisComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        providePrimeNG({ theme: { preset: Aura } }),
        provideRouter([]),
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(AdmissaoDadosPessoaisComponent);
    component = fixture.componentInstance;
    httpTesting = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('keeps advancing blocked until the available CPF check has finished', () => {
    expect(component.podeAvancarParaDependentes()).toBe(false);

    preencherFormularioValido(component);
    expect(component.podeAvancarParaDependentes()).toBe(false);

    component.verificarCpf();
    expect(component.estadoCpf()).toBe('consultando');
    expect(component.podeAvancarParaDependentes()).toBe(false);

    const request = httpTesting.expectOne('/api/admissoes/disponibilidade-cpf?cpf=11144477735');
    request.flush({ disponivel: true });

    expect(component.estadoCpf()).toBe('disponivel');
    expect(component.podeAvancarParaDependentes()).toBe(true);
  });

  it('marks the CPF as unavailable when the API returns a conflict during creation', () => {
    prepararCpfDisponivel(component, httpTesting);

    component.enviar();
    const request = httpTesting.expectOne('/api/admissoes');
    request.flush(
      { title: 'CPF já cadastrado', detail: 'Este CPF já está cadastrado no sistema.' },
      { status: 409, statusText: 'Conflict' },
    );

    expect(component.form.controls.cpf.errors?.['cpfCadastrado']).toBe(true);
    expect(component.estadoCpf()).toBe('cadastrado');
    expect(component.podeAvancarParaDependentes()).toBe(false);
  });

  it('marks the CPF as unavailable when the availability check reports it as registered', () => {
    preencherFormularioValido(component);

    component.verificarCpf();
    httpTesting
      .expectOne('/api/admissoes/disponibilidade-cpf?cpf=11144477735')
      .flush({ disponivel: false });

    expect(component.form.controls.cpf.errors?.['cpfCadastrado']).toBe(true);
    expect(component.estadoCpf()).toBe('cadastrado');
    expect(component.podeAvancarParaDependentes()).toBe(false);
  });

  it('submits the validated form once and retains the admission identifier returned by the API', () => {
    prepararCpfDisponivel(component, httpTesting);

    component.enviar();
    const request = httpTesting.expectOne('/api/admissoes');
    expect(request.request.method).toBe('POST');
    expect(request.request.body.cpf).toBe('11144477735');
    expect(request.request.body.cep).toBe('01001000');
    request.flush({ id: 7, status: 'ADMISSAO_EM_ANDAMENTO' });

    expect(component.admissaoCriada()).toBe(7);
    expect(component.podeAvancarParaDependentes()).toBe(false);
  });
});

function prepararCpfDisponivel(
  component: AdmissaoDadosPessoaisComponent,
  httpTesting: HttpTestingController,
): void {
  preencherFormularioValido(component);
  component.verificarCpf();
  httpTesting.expectOne('/api/admissoes/disponibilidade-cpf?cpf=11144477735').flush({ disponivel: true });
}

function preencherFormularioValido(component: AdmissaoDadosPessoaisComponent): void {
  component.form.setValue(
    {
      nomeCompleto: 'Maria de Souza',
      cpf: '11144477735',
      dataNascimento: '1995-06-15',
      sexo: 'FEMININO',
      estadoCivil: 'SOLTEIRO',
      cep: '01001-000',
      logradouro: 'Praça da Sé',
      numero: '100',
      complemento: '',
      bairro: 'Sé',
      cidade: 'São Paulo',
      uf: 'SP',
    },
    { emitEvent: false },
  );
}
