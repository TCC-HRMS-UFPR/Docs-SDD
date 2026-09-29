import { provideHttpClient } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import Aura from '@primeuix/themes/aura';
import { providePrimeNG } from 'primeng/config';
import { DepartamentoCrudComponent } from '../components/departamento-crud/departamento-crud';
import { DepartamentoFormComponent } from '../components/departamento-form/departamento-form';
import { DiretoriasComponent } from './diretorias';

describe('DiretoriasComponent', () => {
  let fixture: ComponentFixture<DiretoriasComponent>;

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
      imports: [DiretoriasComponent],
      providers: [provideHttpClient(), providePrimeNG({ theme: { preset: Aura } })],
    }).compileComponents();

    fixture = TestBed.createComponent(DiretoriasComponent);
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

  it('renderiza a tela e lista as diretorias', () => {
    expect(fixture.nativeElement.textContent).toContain('Diretorias');
    expect(fixture.nativeElement.textContent).toContain('Nova Diretoria');
    expect(fixture.nativeElement.textContent).toContain('Diretoria de Tecnologia');
  });

  it('abre o modal e impede textos formados apenas por espaços', () => {
    crud().abrirCriacao();
    fixture.detectChanges();

    const form = formulario();
    form.form.controls.nomeDepartamento.setValue('   ');
    form.form.controls.centroCusto.setValue('   ');
    form.form.controls.estabelecimentoId.setValue(1);
    form.aoSalvar();

    expect(form.form.invalid).toBe(true);
    expect(crud().formAberto()).toBe(true);
  });

  it('cria e persiste uma diretoria válida', () => {
    const quantidadeInicial = crud().linhas().length;
    crud().abrirCriacao();
    fixture.detectChanges();

    const form = formulario();
    form.form.controls.nomeDepartamento.setValue('Diretoria de Operações');
    form.form.controls.centroCusto.setValue('CC-OPE-001');
    form.form.controls.estabelecimentoId.setValue(1);
    form.aoSalvar();

    expect(crud().linhas().length).toBe(quantidadeInicial + 1);
    expect(crud().formAberto()).toBe(false);
    expect(localStorage.getItem('volsung:departamentos:v1')).toContain('Diretoria de Operações');
  });

  it('abre edição com os valores atuais', () => {
    crud().abrirEdicao(crud().linhas()[0]);
    fixture.detectChanges();

    expect(formulario().tituloDialogo).toBe('Editar Diretoria');
    expect(formulario().form.controls.nomeDepartamento.value).toBe('Diretoria de Tecnologia');
  });

  it('exclui somente depois da confirmação', () => {
    const quantidadeInicial = crud().linhas().length;
    crud().solicitarExclusao(crud().linhas()[0]);

    expect(crud().linhas().length).toBe(quantidadeInicial);
    crud().confirmarExclusao();

    expect(crud().linhas().length).toBe(quantidadeInicial - 1);
  });
});
