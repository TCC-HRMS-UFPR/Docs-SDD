import { Component, DestroyRef, HostListener, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';
import { ButtonModule } from 'primeng/button';
import { MessageModule } from 'primeng/message';
import { AuthService } from '../../core/services/auth.service';
import { CredencialConta, IdentidadeApiService } from '../../core/services/identidade-api.service';

@Component({
  selector: 'app-trocar-senha',
  imports: [ButtonModule, MessageModule, DatePipe],
  templateUrl: './trocar-senha.html',
})
export class TrocarSenhaComponent implements OnInit {
  private readonly authService = inject(AuthService);
  private readonly api = inject(IdentidadeApiService);
  private readonly destroyRef = inject(DestroyRef);
  readonly credenciais = signal<CredencialConta[]>([]);
  readonly carregando = signal(true);
  loading = false;
  errorMessage = '';

  ngOnInit(): void {
    this.carregar();
  }
  // Voltar do Keycloak pelo navegador restaura a página do cache com os botões ainda desabilitados.
  @HostListener('window:pageshow', ['$event'])
  aoMostrarPagina(evento: PageTransitionEvent): void {
    if (evento.persisted) {
      this.loading = false;
      this.carregar();
    }
  }
  carregar(): void {
    this.errorMessage = '';
    this.carregando.set(true);
    this.api
      .credenciais()
      .pipe(
        finalize(() => this.carregando.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (dados) => this.credenciais.set(dados),
        error: () => {
          this.errorMessage =
            'Não foi possível consultar os métodos de acesso. Verifique sua sessão e tente novamente.';
        },
      });
  }
  nomeMetodo(credencial: CredencialConta): string {
    return credencial.type === 'otp'
      ? 'Aplicativo autenticador (TOTP)'
      : credencial.type === 'webauthn-passwordless'
        ? 'Passkey para entrar sem senha'
        : 'Chave de segurança como segundo fator';
  }
  async alterarSenha(): Promise<void> {
    await this.abrir(() => this.authService.updatePassword());
  }
  async configurarTotp(): Promise<void> {
    await this.abrir(() => this.authService.configurarTotp());
  }
  async cadastrarPasskey(): Promise<void> {
    await this.abrir(() => this.authService.cadastrarPasskey());
  }
  async remover(credencial: CredencialConta): Promise<void> {
    await this.abrir(() => this.authService.removerCredencial(credencial.id));
  }
  private async abrir(acao: () => Promise<void>): Promise<void> {
    if (this.loading) return;
    this.errorMessage = '';
    this.loading = true;
    try {
      await acao();
    } catch {
      this.errorMessage = 'Não foi possível abrir a confirmação de segurança. Tente novamente.';
      this.loading = false;
    }
  }
}
