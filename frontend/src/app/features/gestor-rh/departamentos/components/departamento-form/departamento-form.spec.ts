import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import Aura from '@primeuix/themes/aura';
import { providePrimeNG } from 'primeng/config';
import { Select } from 'primeng/select';

import { ConfiguracaoDepartamentoCrud } from '../../departamentos.models';
import { DepartamentoFormComponent } from './departamento-form';

describe('DepartamentoFormComponent', () => {
  let fixture: ComponentFixture<DepartamentoFormComponent>;

  const config: ConfiguracaoDepartamentoCrud = {
    tipo: 'DIRETORIA',
    titulo: 'Diretorias',
    subtitulo: '',
    rotuloNovo: 'Nova Diretoria',
    rotuloEntidade: 'Diretoria',
    rotuloPai: null,
    paiObrigatorio: false,
  };

  beforeEach(async () => {
    TestBed.overrideComponent(DepartamentoFormComponent, {
      set: {
        template: `
          <form [formGroup]="form">
            <p-select
              formControlName="estabelecimentoId"
              [options]="opcoesEstabelecimentos()"
              optionLabel="nome"
              optionValue="id"
            />
          </form>
        `,
      },
    });

    await TestBed.configureTestingModule({
      imports: [DepartamentoFormComponent],
      providers: [providePrimeNG({ theme: { preset: Aura } })],
    }).compileComponents();

    fixture = TestBed.createComponent(DepartamentoFormComponent);
    fixture.componentRef.setInput('config', config);
    fixture.componentRef.setInput('opcoesEstabelecimentos', [{ id: 1, nome: 'Matriz' }]);
    fixture.componentRef.setInput('opcoesGestores', []);
    fixture.componentRef.setInput('visivel', true);
    fixture.detectChanges();
  });

  afterEach(() => fixture.destroy());

  it('preserva os campos preenchidos ao selecionar um estabelecimento', () => {
    const component = fixture.componentInstance;
    const select = fixture.debugElement.query(By.directive(Select)).componentInstance as Select;

    component.form.controls.nomeDepartamento.setValue('Diretoria de Tecnologia');
    component.form.controls.centroCusto.setValue('CC-TEC-001');

    select.updateModel(1, new Event('click'));
    fixture.detectChanges();

    expect(component.form.getRawValue()).toEqual({
      nomeDepartamento: 'Diretoria de Tecnologia',
      centroCusto: 'CC-TEC-001',
      estabelecimentoId: 1,
      departamentoPaiId: null,
      gestorResponsavelId: null,
    });
  });
});
