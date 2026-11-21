import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import Keycloak from 'keycloak-js';
import { AssistenteChatComponent } from './assistente-chat';
import { AssistenteService } from '../../core/assistente/assistente.service';
import { providePrimeNG } from 'primeng/config';
import Aura from '@primeuix/themes/aura';

describe('chat consultivo', () => {
  const conta = {
    subject: 'conta-ficticia',
    authenticated: true,
    resourceAccess: { 'spring-backend': { roles: ['FUNCIONARIO_RH'] } },
  };
  beforeEach(() => {
    conta.resourceAccess['spring-backend'].roles = ['FUNCIONARIO_RH'];
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        providePrimeNG({ theme: { preset: Aura } }),
        { provide: Keycloak, useValue: conta },
      ],
    });
  });
  it('renderiza resposta como texto e fornece rótulos acessíveis', async () => {
    const f = TestBed.createComponent(AssistenteChatComponent);
    f.detectChanges();
    f.componentInstance.abrir();
    TestBed.inject(AssistenteService).historico.set([
      { papel: 'assistant', conteudo: '<img src=x onerror=alert(1)>' },
    ]);
    f.detectChanges();
    await f.whenStable();
    expect(document.body.textContent).toContain('<img src=x onerror=alert(1)>');
    expect(document.querySelector('#assistente-rh img')).toBeNull();
    expect(document.querySelector('label[for="assistente-pergunta"]')).not.toBeNull();
    expect(document.querySelector('[role="log"]')).not.toBeNull();
    f.destroy();
  });
  it('não apresenta chat aos perfis sem autorização', () => {
    conta.resourceAccess['spring-backend'].roles = ['FUNCIONARIO'];
    const f = TestBed.createComponent(AssistenteChatComponent);
    f.detectChanges();
    expect(f.nativeElement.querySelector('button')).toBeNull();
    f.destroy();
  });
  it('copia somente a expressão, sem chamar cadastros', async () => {
    const writeText = vi.fn().mockResolvedValue(undefined);
    Object.defineProperty(navigator, 'clipboard', { configurable: true, value: { writeText } });
    const f = TestBed.createComponent(AssistenteChatComponent);
    await f.componentInstance.copiar('#SALARIO_BASE * #FATOR');
    expect(writeText).toHaveBeenCalledExactlyOnceWith('#SALARIO_BASE * #FATOR');
    expect(f.componentInstance.avisoCopia()).toContain('Nenhum cadastro');
    f.destroy();
  });
});
