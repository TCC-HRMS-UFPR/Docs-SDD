import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import Aura from '@primeuix/themes/aura';
import { providePrimeNG } from 'primeng/config';
import { Select } from 'primeng/select';

import { EstabelecimentoFormComponent } from './estabelecimento-form';

describe('EstabelecimentoFormComponent', () => {
  let fixture: ComponentFixture<EstabelecimentoFormComponent>;

  beforeEach(async () => {
    TestBed.overrideComponent(EstabelecimentoFormComponent, {
      set: {
        template: `
          <form [formGroup]="form">
            <p-select
              formControlName="empresaId"
              [options]="empresas()"
              optionLabel="razaoSocial"
              optionValue="id"
            />
          </form>
        `,
      },
    });

    await TestBed.configureTestingModule({
      imports: [EstabelecimentoFormComponent],
      providers: [providePrimeNG({ theme: { preset: Aura } })],
    }).compileComponents();

    fixture = TestBed.createComponent(EstabelecimentoFormComponent);
    fixture.componentRef.setInput('empresas', [{ id: 1, razaoSocial: 'Volsung Ltda.' }]);
    fixture.componentRef.setInput('visivel', true);
    fixture.detectChanges();
  });

  afterEach(() => fixture.destroy());

  it('preserva nome e CNPJ ao selecionar uma empresa', () => {
    const component = fixture.componentInstance;
    const select = fixture.debugElement.query(By.directive(Select)).componentInstance as Select;

    component.form.controls.nomeEstabelecimento.setValue('Matriz Curitiba');
    component.form.controls.cnpj.setValue('12345678000195');

    select.updateModel(1, new Event('click'));
    fixture.detectChanges();

    expect(component.form.getRawValue()).toEqual({
      nomeEstabelecimento: 'Matriz Curitiba',
      cnpj: '12345678000195',
      empresaId: 1,
    });
  });
});
