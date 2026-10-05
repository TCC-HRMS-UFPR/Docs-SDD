import { ComponentFixture, TestBed } from '@angular/core/testing';
import Aura from '@primeuix/themes/aura';
import { providePrimeNG } from 'primeng/config';
import { of } from 'rxjs';
import { EstabelecimentosComponent } from './estabelecimentos';
import { EstabelecimentoService } from './estabelecimentos.service';

describe('EstabelecimentosComponent', () => {
  let fixture: ComponentFixture<EstabelecimentosComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [EstabelecimentosComponent],
      providers: [
        providePrimeNG({ theme: { preset: Aura } }),
        {
          provide: EstabelecimentoService,
          useValue: {
            listarTodos: () =>
              of([
                {
                  id: 1,
                  nomeEstabelecimento: 'Matriz Curitiba',
                  cnpj: '12345678000190',
                  empresaId: 1,
                },
              ]),
            listarEmpresas: () => of([{ id: 1, razaoSocial: 'Volsung Tecnologia Ltda.' }]),
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(EstabelecimentosComponent);
    fixture.detectChanges();
  });

  afterEach(() => fixture.destroy());

  it('renderiza o estabelecimento retornado pela API', () => {
    expect(fixture.nativeElement.textContent).toContain('Estabelecimentos');
    expect(fixture.nativeElement.textContent).toContain('Matriz Curitiba');
    expect(fixture.nativeElement.textContent).toContain('12.345.678/0001-90');
  });
});
