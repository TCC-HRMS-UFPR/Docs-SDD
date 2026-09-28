import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { of } from 'rxjs';
import Keycloak from 'keycloak-js';

import { routes } from './app.routes';
import { authGuard } from './core/guards/auth-guard';
import { rhAccessGuard } from './core/guards/rh-access-guard';
import { AuthService } from './core/services/auth.service';
import { AdmissaoDependentesComponent } from './features/admissao-dependentes/admissao-dependentes';

describe('rotas de admissão', () => {
  it('configura a rota de dependentes com os mesmos guards da admissão inicial', () => {
    const route = routes.find((candidate) => candidate.path === 'rh/admissoes/:id/dependentes');

    expect(route?.component).toBe(AdmissaoDependentesComponent);
    expect(route?.canActivate).toEqual([authGuard, rhAccessGuard]);
  });

  it('alcança a continuação de dependentes para um usuário autenticado do RH', async () => {
    await TestBed.configureTestingModule({
      providers: [
        provideRouter(routes),
        {
          provide: AuthService,
          useValue: {
            role$: of('Funcionário de RH'),
            perfisEfetivos$: of(['FUNCIONARIO_RH']),
            logout: () => undefined,
            login: () => Promise.resolve(),
          },
        },
        {
          provide: Keycloak,
          useValue: {
            authenticated: true,
            resourceAccess: { 'spring-backend': { roles: ['FUNCIONARIO_RH'] } },
            realmAccess: { roles: [] },
          },
        },
      ],
    }).compileComponents();

    const harness = await RouterTestingHarness.create();
    const component = await harness.navigateByUrl(
      '/rh/admissoes/7/dependentes',
      AdmissaoDependentesComponent,
    );

    expect(component.admissaoId).toBe('7');
    expect(harness.routeNativeElement?.textContent).toContain('Passo 2 de 4');
  });
});
