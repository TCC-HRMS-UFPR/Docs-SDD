import { provideHttpClient } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import Aura from '@primeuix/themes/aura';
import { providePrimeNG } from 'primeng/config';
import { EstabelecimentoFormComponent } from './components/estabelecimento-form/estabelecimento-form';
import { EstabelecimentosComponent } from './estabelecimentos';

describe('EstabelecimentosComponent', () => {
  let fixture: ComponentFixture<EstabelecimentosComponent>;

  beforeEach(async () => {
    localStorage.clear();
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
    localStorage.setItem(
      'volsung:departamentos:v1',
      JSON.stringify({ registros: [], gestores: [] }),
    );

    TestBed.overrideComponent(EstabelecimentoFormComponent, {
      set: { imports: [], template: '' },
    });

    await TestBed.configureTestingModule({
      imports: [EstabelecimentosComponent],
      providers: [provideHttpClient(), providePrimeNG({ theme: { preset: Aura } })],
    }).compileComponents();

    fixture = TestBed.createComponent(EstabelecimentosComponent);
    fixture.detectChanges();
  });

  afterEach(() => {
    fixture.destroy();
    localStorage.clear();
  });

  function formulario(): EstabelecimentoFormComponent {
    return fixture.debugElement.query(By.directive(EstabelecimentoFormComponent)).componentInstance;
  }

  it('renderiza e lista os estabelecimentos', () => {
    expect(fixture.nativeElement.textContent).toContain('Estabelecimentos');
    expect(fixture.nativeElement.textContent).toContain('Novo Estabelecimento');
    expect(fixture.nativeElement.textContent).toContain('Matriz Curitiba');
    expect(fixture.nativeElement.textContent).toContain('12.345.678/0001-90');
  });

  it('valida nome, CNPJ e empresa antes de salvar', () => {
    fixture.componentInstance.abrirCriacao();
    fixture.detectChanges();

    const form = formulario();
    form.form.controls.nomeEstabelecimento.setValue('   ');
    form.form.controls.cnpj.setValue('123');
    form.aoSalvar();

    expect(form.form.invalid).toBe(true);
    expect(fixture.componentInstance.formAberto()).toBe(true);
  });

  it('cria e persiste um estabelecimento válido', () => {
    const quantidadeInicial = fixture.componentInstance.linhas().length;
    fixture.componentInstance.abrirCriacao();
    fixture.detectChanges();

    const form = formulario();
    form.form.controls.nomeEstabelecimento.setValue('Filial Londrina');
    form.form.controls.cnpj.setValue('11222333000181');
    form.form.controls.empresaId.setValue(1);
    form.aoSalvar();

    expect(fixture.componentInstance.linhas().length).toBe(quantidadeInicial + 1);
    expect(localStorage.getItem('volsung:estabelecimentos:v1')).toContain('Filial Londrina');
  });

  it('abre edição com o formulário preenchido', () => {
    fixture.componentInstance.abrirEdicao(fixture.componentInstance.linhas()[0]);
    fixture.detectChanges();

    expect(formulario().tituloDialogo).toBe('Editar Estabelecimento');
    expect(formulario().form.controls.nomeEstabelecimento.value).toBe('Matriz Curitiba');
  });

  it('exclui somente depois da confirmação', () => {
    const quantidadeInicial = fixture.componentInstance.linhas().length;
    fixture.componentInstance.solicitarExclusao(fixture.componentInstance.linhas()[0]);

    expect(fixture.componentInstance.linhas().length).toBe(quantidadeInicial);
    fixture.componentInstance.confirmarExclusao();

    expect(fixture.componentInstance.linhas().length).toBe(quantidadeInicial - 1);
  });
});
