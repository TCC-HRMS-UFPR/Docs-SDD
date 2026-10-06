import { ComponentFixture, TestBed } from '@angular/core/testing';
import Aura from '@primeuix/themes/aura';
import { providePrimeNG } from 'primeng/config';
import { of } from 'rxjs';
import { JornadaComponent } from './jornada';
import { JornadaTrabalhoService } from './jornada.service';

describe('JornadaComponent', () => {
  let fixture: ComponentFixture<JornadaComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [JornadaComponent],
      providers: [
        providePrimeNG({ theme: { preset: Aura } }),
        {
          provide: JornadaTrabalhoService,
          useValue: {
            listarTodas: () =>
              of([
                {
                  id: 1,
                  descricao: '44 horas semanais',
                  horasSemanais: 44,
                  horasMensais: 220,
                  ativo: true,
                },
              ]),
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(JornadaComponent);
    fixture.detectChanges();
  });

  afterEach(() => fixture.destroy());

  it('renderiza o catálogo de jornadas retornado pela API', () => {
    expect(fixture.nativeElement.textContent).toContain('Jornadas de trabalho');
    expect(fixture.nativeElement.textContent).toContain('44 horas semanais');
    expect(fixture.nativeElement.textContent).toContain('220 h');
  });
});
