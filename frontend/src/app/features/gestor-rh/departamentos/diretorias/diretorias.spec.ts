import { ComponentFixture, TestBed } from '@angular/core/testing';
import Aura from '@primeuix/themes/aura';
import { providePrimeNG } from 'primeng/config';
import { of } from 'rxjs';
import { EstabelecimentoService } from '../../../rh-admin/estabelecimentos/estabelecimentos.service';
import { DepartamentoService } from '../departamentos.service';
import { DiretoriasComponent } from './diretorias';

describe('DiretoriasComponent', () => {
  let fixture: ComponentFixture<DiretoriasComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DiretoriasComponent],
      providers: [
        providePrimeNG({ theme: { preset: Aura } }),
        {
          provide: DepartamentoService,
          useValue: {
            listarPorTipo: () =>
              of([
                {
                  id: 1,
                  nomeDepartamento: 'Diretoria de Tecnologia',
                  centroCusto: 'CC-TEC-001',
                  estabelecimentoId: 1,
                  departamentoPaiId: null,
                  gestorResponsavelId: 4,
                },
              ]),
            listarGestores: () => of([{ id: 4, nome: 'Ana Souza' }]),
            listarOpcoesPai: () => of([]),
          },
        },
        {
          provide: EstabelecimentoService,
          useValue: {
            listarTodos: () => of([{ id: 1, nomeEstabelecimento: 'Matriz Curitiba' }]),
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(DiretoriasComponent);
    fixture.detectChanges();
  });

  afterEach(() => fixture.destroy());

  it('renderiza a diretoria retornada pela API', () => {
    expect(fixture.nativeElement.textContent).toContain('Diretorias');
    expect(fixture.nativeElement.textContent).toContain('Diretoria de Tecnologia');
    expect(fixture.nativeElement.textContent).toContain('Matriz Curitiba');
  });
});
