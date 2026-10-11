import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { IdentidadeApiService } from './identidade-api.service';

describe('IdentidadeApiService', () => {
  let http: HttpTestingController;
  let api: IdentidadeApiService;
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    api = TestBed.inject(IdentidadeApiService);
  });
  afterEach(() => http.verify());
  it('loads only the current account methods without a user identifier supplied by the browser', () => {
    api.credenciais().subscribe();
    http.expectOne('/api/conta/credenciais').flush([]);
  });
  it('uses the backend for business role assignment and removal', () => {
    api.alterarPerfil(7, 'GESTOR', true).subscribe();
    const assign = http.expectOne('/api/colaboradores/7/perfis/GESTOR');
    expect(assign.request.method).toBe('PUT');
    assign.flush({});
    api.alterarPerfil(7, 'FUNCIONARIO_RH', false).subscribe();
    const remove = http.expectOne('/api/colaboradores/7/perfis/FUNCIONARIO_RH');
    expect(remove.request.method).toBe('DELETE');
    remove.flush({});
  });
});
