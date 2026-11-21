import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';

import { HomeComponent } from './home';
import { AuthService } from '../../core/services/auth.service';
import { Perfil } from '../../core/auth/roles';

function montar(perfis: Perfil[]): ComponentFixture<HomeComponent> {
  TestBed.configureTestingModule({
    imports: [HomeComponent],
    providers: [
      provideRouter([]),
      {
        provide: AuthService,
        useValue: { role$: of('Perfil'), perfisEfetivos: () => perfis, logout: vi.fn() },
      },
    ],
  });
  const fixture = TestBed.createComponent(HomeComponent);
  fixture.detectChanges();
  return fixture;
}

describe('HomeComponent', () => {
  it('mostra ao funcionário só os atalhos do seu perfil', () => {
    const texto = montar(['FUNCIONARIO']).nativeElement.textContent as string;

    expect(texto).toContain('Meus holerites');
    expect(texto).toContain('Organograma');
    expect(texto).not.toContain('Folha de pagamento');
    expect(texto).not.toContain('Minha equipe');
    expect(texto).not.toContain('Motor de cálculo');
  });

  it('mostra ao Gestor de RH os atalhos de gestão e de operação', () => {
    const texto = montar(['FUNCIONARIO', 'GESTOR', 'FUNCIONARIO_RH', 'GESTOR_RH']).nativeElement
      .textContent as string;

    expect(texto).toContain('Minha equipe');
    expect(texto).toContain('Folha de pagamento');
    expect(texto).toContain('Motor de cálculo');
    expect(texto).toContain('Trilha de auditoria');
  });
});
