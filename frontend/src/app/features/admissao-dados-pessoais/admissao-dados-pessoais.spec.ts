import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { providePrimeNG } from 'primeng/config';
import Aura from '@primeuix/themes/aura';
import { of } from 'rxjs';

import { AdmissaoDadosPessoaisComponent } from './admissao-dados-pessoais';
import { AuthService } from '../../core/services/auth.service';

describe('AdmissaoDadosPessoaisComponent', () => {
  let component: AdmissaoDadosPessoaisComponent;
  let fixture: ComponentFixture<AdmissaoDadosPessoaisComponent>;
  let httpTesting: HttpTestingController;
  let router: Router;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AdmissaoDadosPessoaisComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        providePrimeNG({ theme: { preset: Aura } }),
        provideRouter([{ path: 'dashboard', component: DashboardStubComponent }]),
        {
          provide: AuthService,
          useValue: { role$: of(''), perfisEfetivos$: of([]), logout: vi.fn() },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(AdmissaoDadosPessoaisComponent);
    component = fixture.componentInstance;
    httpTesting = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
    vi.spyOn(router, 'navigate').mockResolvedValue(true);
    fixture.detectChanges();
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('limita a colagem no CPF e mantém DOM e formulário com a mesma máscara', async () => {
    const input = fixture.nativeElement.querySelector('input#cpf') as HTMLInputElement;
    input.value = '1114447773512345';
    input.dispatchEvent(new Event('input', { bubbles: true }));
    await vi.waitFor(() => expect(input.value).toBe('111.444.777-35'));
    expect(input.maxLength).toBe(14);
    expect(component.form.controls.cpf.value).toBe('111.444.777-35');
  });

  it('mantém os separadores ao digitar o CPF e permite apagar o último dígito', async () => {
    const input = fixture.nativeElement.querySelector('input#cpf') as HTMLInputElement;
    for (const digit of '11144477735') {
      input.value = input.value.replace(/_/g, '') + digit;
      input.dispatchEvent(new Event('input', { bubbles: true }));
      await vi.waitFor(() => expect(component.form.controls.cpf.value).toBe(input.value));
      expect(input.value.length).toBeLessThanOrEqual(14);
    }
    expect(input.value).toBe('111.444.777-35');
    input.value = input.value.slice(0, -1);
    input.dispatchEvent(new Event('input', { bubbles: true }));
    await vi.waitFor(() =>
      expect(component.form.controls.cpf.value.replace(/\D/g, '')).toHaveLength(10),
    );
    expect(component.form.controls.cpf.invalid).toBe(true);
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

  it('marks only the personal e-mail when the API reports an e-mail conflict', () => {
    prepararCpfDisponivel(component, httpTesting);

    component.enviar();
    httpTesting.expectOne('/api/admissoes').flush(
      {
        title: 'E-mail pessoal já cadastrado',
        detail: 'Este e-mail pessoal já está cadastrado no sistema.',
      },
      { status: 409, statusText: 'Conflict' },
    );

    expect(component.form.controls.emailPessoal.errors?.['emailPessoalJaCadastrado']).toBe(true);
    expect(component.form.controls.cpf.errors?.['cpfCadastrado']).toBeUndefined();
    expect(component.estadoCpf()).toBe('disponivel');
    expect(component.erroEnvio()).toBe('Este e-mail pessoal já está cadastrado no sistema.');
  });

  it('keeps the form available for correction when creation fails', () => {
    prepararCpfDisponivel(component, httpTesting);

    component.enviar();
    httpTesting
      .expectOne('/api/admissoes')
      .flush({ detail: 'Não foi possível salvar os dados.' }, { status: 500, statusText: 'Error' });

    expect(component.salvando()).toBe(false);
    expect(component.form.controls.nomeCompleto.value).toBe('Maria de Souza');
    expect(component.podeAvancarParaDependentes()).toBe(true);
    expect(component.erroEnvio()).toBe('Não foi possível salvar os dados.');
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

  it('ignores an outdated CPF availability response', () => {
    preencherFormularioValido(component);
    component.verificarCpf();
    const firstRequest = httpTesting.expectOne(
      '/api/admissoes/disponibilidade-cpf?cpf=11144477735',
    );

    component.form.controls.cpf.setValue('52998224725');
    component.verificarCpf();
    const secondRequest = httpTesting.expectOne(
      '/api/admissoes/disponibilidade-cpf?cpf=52998224725',
    );

    secondRequest.flush({ disponivel: true });
    firstRequest.flush({ disponivel: false });

    expect(component.estadoCpf()).toBe('disponivel');
    expect(component.form.controls.cpf.errors?.['cpfCadastrado']).toBeUndefined();
  });

  it('locks the address supplied by a complete ViaCEP response until the CEP changes', () => {
    vi.useFakeTimers();
    component.form.controls.cep.setValue('01001-000');
    vi.advanceTimersByTime(250);
    const request = httpTesting.expectOne('https://viacep.com.br/ws/01001000/json/');
    request.flush({
      logradouro: 'Praça da Sé',
      bairro: 'Sé',
      localidade: 'São Paulo',
      uf: 'SP',
    });

    expect(component.form.controls.logradouro.disabled).toBe(true);
    expect(component.form.controls.bairro.disabled).toBe(true);
    expect(component.form.controls.cidade.disabled).toBe(true);
    expect(component.form.controls.uf.disabled).toBe(true);
    vi.useRealTimers();
  });

  it('submits the validated form once and advances to dependents after persistence', () => {
    prepararCpfDisponivel(component, httpTesting);

    component.enviar();
    const request = httpTesting.expectOne('/api/admissoes');
    expect(request.request.method).toBe('POST');
    expect(request.request.body.cpf).toBe('11144477735');
    expect(request.request.body.cep).toBe('01001000');
    request.flush({ id: 7, status: 'ADMISSAO_EM_ANDAMENTO' });

    expect(component.admissaoCriada()).toBe(7);
    expect(component.podeAvancarParaDependentes()).toBe(false);
    expect(router.navigate).toHaveBeenCalledWith(['/rh/admissoes', 7, 'dependentes']);
  });

  it('cancels only the local form when the admission has not been persisted', () => {
    preencherFormularioValido(component);

    component.confirmarCancelamento();

    httpTesting.expectNone('/api/admissoes/7/cancelamento');
    expect(component.admissaoCriada()).toBeNull();
    expect(component.form.controls.nomeCompleto.value).toBe('');
    expect(router.navigate).toHaveBeenCalledWith(['/rh/admissoes']);
  });

  it('does not cancel or navigate while admission creation is pending', () => {
    prepararCpfDisponivel(component, httpTesting);

    component.enviar();
    const request = httpTesting.expectOne('/api/admissoes');
    expect(component.salvando()).toBe(true);

    component.abrirCancelamento();
    expect(component.cancelarVisivel()).toBe(false);

    component.cancelarVisivel.set(true);
    component.confirmarCancelamento();

    httpTesting.expectNone('/api/admissoes/7/cancelamento');
    expect(component.cancelarVisivel()).toBe(true);
    expect(component.form.controls.nomeCompleto.value).toBe('Maria de Souza');
    expect(router.navigate).not.toHaveBeenCalled();

    request.flush({ id: 7, status: 'ADMISSAO_EM_ANDAMENTO' });
  });

  it('cancels a persisted admission through the backend before clearing the form', () => {
    component.admissaoCriada.set(7);

    component.confirmarCancelamento();

    const request = httpTesting.expectOne('/api/admissoes/7/cancelamento');
    expect(request.request.method).toBe('POST');
    request.flush({ id: 7, status: 'CANCELADA' });

    expect(component.admissaoCriada()).toBeNull();
    expect(router.navigate).toHaveBeenCalledWith(['/rh/admissoes']);
  });
});

@Component({ template: '' })
class DashboardStubComponent {}

function prepararCpfDisponivel(
  component: AdmissaoDadosPessoaisComponent,
  httpTesting: HttpTestingController,
): void {
  preencherFormularioValido(component);
  component.verificarCpf();
  httpTesting
    .expectOne('/api/admissoes/disponibilidade-cpf?cpf=11144477735')
    .flush({ disponivel: true });
}

function preencherFormularioValido(component: AdmissaoDadosPessoaisComponent): void {
  component.form.setValue(
    {
      nomeCompleto: 'Maria de Souza',
      cpf: '11144477735',
      dataNascimento: '1995-06-15',
      sexo: 'FEMININO',
      estadoCivil: 'SOLTEIRO',
      rg: '',
      emailPessoal: 'maria.souza@example.com',
      telefone: '',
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
