import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-trocar-senha',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './trocar-senha.html'
})
export class TrocarSenhaComponent {
  currentPassword = '';
  newPassword = '';
  confirmPassword = '';
  errorMessage = '';
  successMessage = '';

  private authService = inject(AuthService);
  private router = inject(Router);

  get canSubmit(): boolean {
    return !!this.currentPassword && !!this.newPassword && !!this.confirmPassword;
  }

  alterarSenha() {
    this.errorMessage = '';
    this.successMessage = '';

    if (!this.canSubmit) {
      this.errorMessage = 'Todos os campos devem ser preenchidos';
      return;
    }

    if (this.newPassword !== this.confirmPassword) {
      this.errorMessage = 'As novas senhas não são iguais';
      return;
    }

    if (this.currentPassword === this.newPassword) {
      this.errorMessage = 'A nova senha não pode ser igual à senha atual';
      return;
    }

    this.successMessage = 'Sua senha foi alterada com sucesso!';
    this.currentPassword = '';
    this.newPassword = '';
    this.confirmPassword = '';
  }

  cancelar() {
    this.router.navigate(['/dashboard']);
  }

  sair() {
    this.authService.logout();
    this.router.navigate(['/login']);
  }
}
