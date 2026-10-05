import { ComponentFixture, TestBed } from '@angular/core/testing';
import Aura from '@primeuix/themes/aura';
import { providePrimeNG } from 'primeng/config';
import { of } from 'rxjs';
import { EstabelecimentoService } from '../../../rh-admin/estabelecimentos/estabelecimentos.service';
import { DepartamentoService } from '../departamentos.service';
import { CoordenacoesComponent } from './coordenacoes';

describe('CoordenacoesComponent', () => {
  let fixture: ComponentFixture<CoordenacoesComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CoordenacoesComponent],
      providers: [
        providePrimeNG({ theme: { preset: Aura } }),
        {
          provide: DepartamentoService,
          useValue: {
            listarPorTipo: () =>
              of([
                {
                  id: 3,
                  nomeDepartamento: 'Coordenação de Backend',
                  centroCusto: 'CC-TEC-111',
                  estabelecimentoId: 1,
                  departamentoPaiId: 2,
                  gestorResponsavelId: 4,
                },
              ]),
            listarGestores: () => of([{ id: 4, nome: 'Ana Souza' }]),
            listarOpcoesPai: () =>
              of([{ id: 2, nome: 'Gerência de Desenvolvimento', estabelecimentoId: 1 }]),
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

    fixture = TestBed.createComponent(CoordenacoesComponent);
    fixture.detectChanges();
  });

  afterEach(() => fixture.destroy());

  it('renderiza a coordenação e a gerência relacionada', () => {
    expect(fixture.nativeElement.textContent).toContain('Coordenações');
    expect(fixture.nativeElement.textContent).toContain('Coordenação de Backend');
    expect(fixture.nativeElement.textContent).toContain('Gerência de Desenvolvimento');
  });
});
