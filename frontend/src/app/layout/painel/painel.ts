import { Component, inject } from '@angular/core';
import { AsyncPipe } from '@angular/common';
import { Router, RouterOutlet } from '@angular/router';
import { SidebarComponent } from '../sidebar/sidebar';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-painel-layout',
  standalone: true,
  imports: [AsyncPipe, RouterOutlet, SidebarComponent],
  templateUrl: './painel.html'
})
export class PainelLayoutComponent {
  private authService = inject(AuthService);
  private router = inject(Router);

  readonly role$ = this.authService.role$;

  sair() {
    this.authService.logout();
    this.router.navigate(['/login']);
  }
}
