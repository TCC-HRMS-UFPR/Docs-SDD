import { Component, inject } from '@angular/core';
import { ButtonModule } from 'primeng/button';
import { MessageModule } from 'primeng/message';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-trocar-senha',
  standalone: true,
  imports: [ButtonModule, MessageModule],
  templateUrl: './trocar-senha.html',
})
export class TrocarSenhaComponent {
  private readonly authService = inject(AuthService);

  loading = false;
  errorMessage = '';

  async alterarSenha(): Promise<void> {
    this.errorMessage = '';
    this.loading = true;

    try {
      await this.authService.updatePassword();
    } catch {
      this.errorMessage = 'Não foi possível abrir o fluxo de alteração de senha.';
      this.loading = false;
    }
  }

  async abrirCentralDaConta(): Promise<void> {
    this.errorMessage = '';
    try {
      await this.authService.abrirCentralDaConta();
    } catch {
      this.errorMessage = 'Não foi possível abrir a central de segurança da conta.';
    }
  }
}
