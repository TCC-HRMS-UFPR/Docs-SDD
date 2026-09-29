import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Departamento } from './departamentos.models';
import { DepartamentoService } from './departamentos.service';

describe('DepartamentoService', () => {
  let service: DepartamentoService;
  let http: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(DepartamentoService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
    localStorage.clear();
  });

  it('carrega o JSON e inicializa o localStorage na primeira utilização', () => {
    let registros: Departamento[] = [];
    service.listarTodos().subscribe((value) => (registros = value));

    http.expectOne('/mock-data/estrutura-organizacional.json').flush({
      departamentos: [
        {
          id: 1,
          nomeDepartamento: 'Diretoria de Tecnologia',
          centroCusto: 'CC-TEC-001',
          estabelecimentoId: 1,
          departamentoPaiId: null,
          gestorResponsavelId: null,
        },
      ],
      gestores: [],
    });

    expect(registros).toHaveLength(1);
    expect(localStorage.getItem('volsung:departamentos:v1')).toContain('Diretoria de Tecnologia');
  });

  it('usa os dados existentes no localStorage sem sobrescrevê-los pelo JSON', () => {
    localStorage.setItem(
      'volsung:departamentos:v1',
      JSON.stringify({
        registros: [
          {
            id: 8,
            nomeDepartamento: 'Diretoria Local',
            centroCusto: 'CC-LOCAL',
            estabelecimentoId: 1,
            departamentoPaiId: null,
            gestorResponsavelId: null,
          },
        ],
        gestores: [],
      }),
    );

    let registros: Departamento[] = [];
    service.listarTodos().subscribe((value) => (registros = value));

    http.expectNone('/mock-data/estrutura-organizacional.json');
    expect(registros[0].nomeDepartamento).toBe('Diretoria Local');
  });
});
