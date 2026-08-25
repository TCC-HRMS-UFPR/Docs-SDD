import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { FormsModule } from '@angular/forms';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './login.html'
})
export class LoginComponent {
  email = '';
  password = '';
  errorMessage = '';
  private authService = inject(AuthService);
  private router = inject(Router);

  fazerLogin() {
    this.errorMessage = '';

    if (this.email && this.password) {
      this.authService.login(this.email);
      this.router.navigate(['/dashboard']);
      return;
    }

    this.errorMessage = !this.email ? 'Informe seu login' : 'Digite sua senha';
  }
}