import { provideHttpClient } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import Aura from '@primeuix/themes/aura';
import { providePrimeNG } from 'primeng/config';
import { DepartamentoCrudComponent } from '../components/departamento-crud/departamento-crud';
import { DepartamentoFormComponent } from '../components/departamento-form/departamento-form';
import { GerenciasComponent } from './gerencias';

describe('GerenciasComponent', () => {
  let fixture: ComponentFixture<GerenciasComponent>;

  beforeEach(async () => {
    localStorage.clear();
    localStorage.setItem(
      'volsung:departamentos:v1',
      JSON.stringify({
        registros: [
          {
            id: 1,
            nomeDepartamento: 'Diretoria de Tecnologia',
            centroCusto: 'CC-TEC-001',
            estabelecimentoId: 1,
            departamentoPaiId: null,
            gestorResponsavelId: 1,
          },
          {
            id: 2,
            nomeDepartamento: 'Gerência de Desenvolvimento',
            centroCusto: 'CC-TEC-011',
            estabelecimentoId: 1,
            departamentoPaiId: 1,
            gestorResponsavelId: 1,
          },
        ],
        gestores: [{ id: 1, nome: 'Ana Souza' }],
      }),
    );
    localStorage.setItem(
      'volsung:estabelecimentos:v1',
      JSON.stringify({
        registros: [
          {
            id: 1,
            nomeEstabelecimento: 'Matriz Curitiba',
            cnpj: '12345678000190',
            empresaId: 1,
          },
        ],
        empresas: [{ id: 1, razaoSocial: 'Volsung Tecnologia Ltda.' }],
      }),
    );

    TestBed.overrideComponent(DepartamentoFormComponent, {
      set: { imports: [], template: '' },
    });

    await TestBed.configureTestingModule({
      imports: [GerenciasComponent],
      providers: [provideHttpClient(), providePrimeNG({ theme: { preset: Aura } })],
    }).compileComponents();

    fixture = TestBed.createComponent(GerenciasComponent);
    fixture.detectChanges();
  });

  afterEach(() => {
    fixture.destroy();
    localStorage.clear();
  });

  function crud(): DepartamentoCrudComponent {
    return fixture.debugElement.query(By.directive(DepartamentoCrudComponent)).componentInstance;
  }

  function formulario(): DepartamentoFormComponent {
    return fixture.debugElement.query(By.directive(DepartamentoFormComponent)).componentInstance;
  }

  it('renderiza a tela com a coluna Diretoria', () => {
    expect(fixture.nativeElement.textContent).toContain('Gerências');
    expect(fixture.nativeElement.textContent).toContain('Nova Gerência');
    expect(fixture.nativeElement.textContent).toContain('Diretoria');
    expect(fixture.nativeElement.textContent).toContain('Gerência de Desenvolvimento');
  });

  it('exige uma diretoria do mesmo estabelecimento', () => {
    const quantidadeInicial = crud().linhas().length;
    crud().abrirCriacao();
    fixture.detectChanges();

    const form = formulario();
    form.form.controls.nomeDepartamento.setValue('Gerência de Operações');
    form.form.controls.centroCusto.setValue('CC-OPE-011');
    form.form.controls.estabelecimentoId.setValue(1);
    form.aoSalvar();

    expect(form.form.controls.departamentoPaiId.invalid).toBe(true);
    expect(crud().linhas().length).toBe(quantidadeInicial);

    form.form.controls.departamentoPaiId.setValue(1);
    form.aoSalvar();

    expect(crud().linhas().length).toBe(quantidadeInicial + 1);
    expect(crud().formAberto()).toBe(false);
  });
});
