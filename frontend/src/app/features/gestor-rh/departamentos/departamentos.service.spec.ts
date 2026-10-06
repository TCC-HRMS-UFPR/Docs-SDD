import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Departamento } from './departamentos.models';
import { DepartamentoService } from './departamentos.service';

describe('DepartamentoService', () => {
  let service: DepartamentoService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(DepartamentoService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('consulta departamentos na API autenticada', () => {
    let registros: Departamento[] = [];
    service.listarTodos().subscribe((value) => (registros = value));

    const request = http.expectOne('/api/departamentos');
    expect(request.request.method).toBe('GET');
    request.flush([
      {
        id: 1,
        nomeDepartamento: 'Diretoria de Tecnologia',
        centroCusto: 'CC-TEC-001',
        estabelecimentoId: 1,
        departamentoPaiId: null,
        gestorResponsavelId: null,
      },
    ]);

    expect(registros).toHaveLength(1);
  });

  it('cria departamento pelo endpoint do backend', () => {
    service
      .criar('DIRETORIA', {
        nomeDepartamento: ' Diretoria de Operações ',
        centroCusto: ' CC-OPE-001 ',
        estabelecimentoId: 1,
        departamentoPaiId: 99,
        gestorResponsavelId: null,
      })
      .subscribe();

    const request = http.expectOne('/api/departamentos');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      nomeDepartamento: 'Diretoria de Operações',
      centroCusto: 'CC-OPE-001',
      estabelecimentoId: 1,
      departamentoPaiId: null,
      gestorResponsavelId: null,
    });
    request.flush({ id: 7 });
  });

  it('obtém colaboradores ativos para a seleção de gestor', () => {
    let gestores: { id: number; nome: string }[] = [];
    service.listarGestores().subscribe((value) => (gestores = value));

    http.expectOne('/api/colaboradores').flush([{ id: 4, nomeCompleto: 'Ana Souza' }]);

    expect(gestores).toEqual([{ id: 4, nome: 'Ana Souza' }]);
  });
});
