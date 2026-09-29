import { provideHttpClient } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import Aura from '@primeuix/themes/aura';
import { providePrimeNG } from 'primeng/config';
import { DepartamentoCrudComponent } from '../components/departamento-crud/departamento-crud';
import { DepartamentoFormComponent } from '../components/departamento-form/departamento-form';
import { CoordenacoesComponent } from './coordenacoes';

describe('CoordenacoesComponent', () => {
  let fixture: ComponentFixture<CoordenacoesComponent>;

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
          {
            id: 3,
            nomeDepartamento: 'Coordenação de Backend',
            centroCusto: 'CC-TEC-111',
            estabelecimentoId: 1,
            departamentoPaiId: 2,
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
      imports: [CoordenacoesComponent],
      providers: [provideHttpClient(), providePrimeNG({ theme: { preset: Aura } })],
    }).compileComponents();

    fixture = TestBed.createComponent(CoordenacoesComponent);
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

  it('renderiza a tela com a coluna Gerência', () => {
    expect(fixture.nativeElement.textContent).toContain('Coordenações');
    expect(fixture.nativeElement.textContent).toContain('Nova Coordenação');
    expect(fixture.nativeElement.textContent).toContain('Gerência');
    expect(fixture.nativeElement.textContent).toContain('Coordenação de Backend');
  });

  it('exige uma gerência do mesmo estabelecimento', () => {
    const quantidadeInicial = crud().linhas().length;
    crud().abrirCriacao();
    fixture.detectChanges();

    const form = formulario();
    form.form.controls.nomeDepartamento.setValue('Coordenação de Operações');
    form.form.controls.centroCusto.setValue('CC-OPE-111');
    form.form.controls.estabelecimentoId.setValue(1);
    form.aoSalvar();

    expect(form.form.controls.departamentoPaiId.invalid).toBe(true);
    expect(crud().linhas().length).toBe(quantidadeInicial);

    form.form.controls.departamentoPaiId.setValue(2);
    form.aoSalvar();

    expect(crud().linhas().length).toBe(quantidadeInicial + 1);
    expect(crud().formAberto()).toBe(false);
  });
});
