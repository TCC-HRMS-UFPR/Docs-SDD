import { ComponentFixture, TestBed } from '@angular/core/testing';
import Aura from '@primeuix/themes/aura';
import { providePrimeNG } from 'primeng/config';
import { of } from 'rxjs';
import { EstabelecimentoService } from '../../../rh-admin/estabelecimentos/estabelecimentos.service';
import { DepartamentoService } from '../departamentos.service';
import { GerenciasComponent } from './gerencias';

describe('GerenciasComponent', () => {
  let fixture: ComponentFixture<GerenciasComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [GerenciasComponent],
      providers: [
        providePrimeNG({ theme: { preset: Aura } }),
        {
          provide: DepartamentoService,
          useValue: {
            listarPorTipo: () =>
              of([
                {
                  id: 2,
                  nomeDepartamento: 'Gerência de Desenvolvimento',
                  centroCusto: 'CC-TEC-011',
                  estabelecimentoId: 1,
                  departamentoPaiId: 1,
                  gestorResponsavelId: 4,
                },
              ]),
            listarGestores: () => of([{ id: 4, nome: 'Ana Souza' }]),
            listarOpcoesPai: () =>
              of([{ id: 1, nome: 'Diretoria de Tecnologia', estabelecimentoId: 1 }]),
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

    fixture = TestBed.createComponent(GerenciasComponent);
    fixture.detectChanges();
  });

  afterEach(() => fixture.destroy());

  it('renderiza a gerência e a diretoria relacionada', () => {
    expect(fixture.nativeElement.textContent).toContain('Gerências');
    expect(fixture.nativeElement.textContent).toContain('Gerência de Desenvolvimento');
    expect(fixture.nativeElement.textContent).toContain('Diretoria de Tecnologia');
  });
});
