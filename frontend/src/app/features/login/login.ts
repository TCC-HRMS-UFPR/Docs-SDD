import { Component, inject } from '@angular/core';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  templateUrl: './login.html',
})
export class LoginComponent {
  private readonly authService = inject(AuthService);

  loading = false;
  errorMessage = '';

  async fazerLogin(): Promise<void> {
    this.errorMessage = '';
    this.loading = true;

    try {
      await this.authService.login();
    } catch {
      this.errorMessage = 'Não foi possível iniciar o login. Tente novamente.';
      this.loading = false;
    }
  }
}
