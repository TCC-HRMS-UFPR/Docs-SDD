import { ComponentFixture, TestBed } from '@angular/core/testing';
import Aura from '@primeuix/themes/aura';
import { providePrimeNG } from 'primeng/config';
import { of } from 'rxjs';
import { EmpresaComponent } from './empresa';
import { EmpresaService } from './empresa.service';

describe('EmpresaComponent', () => {
  let fixture: ComponentFixture<EmpresaComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [EmpresaComponent],
      providers: [
        providePrimeNG({ theme: { preset: Aura } }),
        {
          provide: EmpresaService,
          useValue: {
            listarTodos: () =>
              of([
                {
                  id: 1,
                  razaoSocial: 'Volsung Tecnologia Ltda.',
                  cnpjPrincipal: '12345678000195',
                  enquadramentoTributario: 'Lucro Presumido',
                  aliquotaRat: 2,
                  fatorFap: 1,
                },
              ]),
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(EmpresaComponent);
    fixture.detectChanges();
  });

  afterEach(() => fixture.destroy());

  it('renderiza os dados da empresa retornados pela API', () => {
    expect(fixture.nativeElement.textContent).toContain('Empresa');
    expect(fixture.nativeElement.textContent).toContain('Volsung Tecnologia Ltda.');
    expect(fixture.nativeElement.textContent).toContain('12.345.678/0001-95');
  });
});
