import { ComponentFixture, TestBed } from '@angular/core/testing';
import Aura from '@primeuix/themes/aura';
import { providePrimeNG } from 'primeng/config';
import { of } from 'rxjs';
import { CargosComponent } from './cargos';
import { CargoService } from './cargos.service';

describe('CargosComponent', () => {
  let fixture: ComponentFixture<CargosComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CargosComponent],
      providers: [
        providePrimeNG({ theme: { preset: Aura } }),
        {
          provide: CargoService,
          useValue: {
            listarTodos: () =>
              of([
                {
                  id: 1,
                  titulo: 'Analista de RH',
                  cbo: '2524-05',
                  pisoSalarial: 3000,
                  tetoSalarial: 5000,
                  ativo: true,
                },
              ]),
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(CargosComponent);
    fixture.detectChanges();
  });

  afterEach(() => fixture.destroy());

  it('renderiza o catálogo de cargos retornado pela API', () => {
    expect(fixture.nativeElement.textContent).toContain('Cargos');
    expect(fixture.nativeElement.textContent).toContain('Analista de RH');
    expect(fixture.nativeElement.textContent).toContain('2524-05');
  });
});
