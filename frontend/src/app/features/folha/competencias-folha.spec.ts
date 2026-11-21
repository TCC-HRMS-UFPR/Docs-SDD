import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import Aura from '@primeuix/themes/aura';
import { providePrimeNG } from 'primeng/config';

import { AuthService } from '../../core/services/auth.service';
import { CompetenciasFolhaComponent } from './competencias-folha';
import { competenciaNovembroAberta, competenciaOutubro, problema } from './folha-api.exemplos';

const LISTA = '/api/fluxos-calculo/FOLHA_PAGAMENTO/competencias';

function montar(gestorRh: boolean): {
  fixture: ComponentFixture<CompetenciasFolhaComponent>;
  http: HttpTestingController;
} {
  TestBed.configureTestingModule({
    imports: [CompetenciasFolhaComponent],
    providers: [
      provideHttpClient(),
      provideHttpClientTesting(),
      provideRouter([]),
      providePrimeNG({ theme: { preset: Aura } }),
      { provide: AuthService, useValue: { hasAnyRole: () => gestorRh } },
    ],
  });
  const fixture = TestBed.createComponent(CompetenciasFolhaComponent);
  const http = TestBed.inject(HttpTestingController);
  http.expectOne(LISTA).flush([competenciaNovembroAberta(), competenciaOutubro()]);
  fixture.detectChanges();
  return { fixture, http };
}

describe('CompetenciasFolhaComponent', () => {
  afterEach(() => TestBed.inject(HttpTestingController).verify());

  it('lista as competências vindas do banco, com status e totais', () => {
    const { fixture } = montar(true);
    const texto = fixture.nativeElement.textContent as string;

    expect(texto).toContain('Novembro/2026');
    expect(texto).toContain('Outubro/2026');
    expect(texto).toContain('Fechada');
    expect(texto).toContain('67.801,04');
    expect(
      fixture.nativeElement.querySelector('a[href*="competencias/2026-10/revisao"]'),
    ).not.toBeNull();
  });

  it('mostra o conflito do backend ao abrir uma competência repetida', () => {
    const { fixture, http } = montar(true);
    const componente = fixture.componentInstance;
    componente.form.setValue({ ano: 2026, mes: 'OUTUBRO' });

    componente.criar();
    const criacao = http.expectOne(LISTA);
    expect(criacao.request.body).toEqual({ ano: 2026, mes: 'OUTUBRO' });
    criacao.flush(problema('A competência OUTUBRO/2026 ORDINARIA já existe.'), {
      status: 409,
      statusText: 'Conflict',
    });

    expect(componente.erroDialogo()).toBe('A competência OUTUBRO/2026 ORDINARIA já existe.');
  });

  it('não mostra a exclusão para quem não é Gestor de RH', () => {
    const { fixture } = montar(false);
    expect(fixture.nativeElement.querySelector('[aria-label^="Excluir competência"]')).toBeNull();
  });

  it('exclui pelo caminho AAAA-MM e recarrega a lista quando o Gestor de RH confirma', () => {
    const { fixture, http } = montar(true);
    expect(
      fixture.nativeElement.querySelector('[aria-label^="Excluir competência"]'),
    ).not.toBeNull();
    const componente = fixture.componentInstance;

    componente.confirmarExclusao(competenciaNovembroAberta());
    componente.excluir();
    const exclusao = http.expectOne(`${LISTA}/2026-11`);
    expect(exclusao.request.method).toBe('DELETE');
    exclusao.flush(null, { status: 204, statusText: 'No Content' });
    http.expectOne(LISTA).flush([competenciaOutubro()]);

    expect(componente.competencias()).toHaveLength(1);
    expect(componente.mensagemSucesso()).toContain('Novembro/2026');
  });
});
