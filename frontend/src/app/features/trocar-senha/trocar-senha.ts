import { Component, inject } from '@angular/core';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-trocar-senha',
  standalone: true,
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
}
