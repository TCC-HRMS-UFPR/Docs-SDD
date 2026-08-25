import { Component, inject } from '@angular/core';
import { AsyncPipe } from '@angular/common';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-sidebar',
  standalone: true,
  imports: [AsyncPipe, RouterLink, RouterLinkActive],
  templateUrl: './sidebar.html'
})
export class SidebarComponent {
  private authService = inject(AuthService);
  private router = inject(Router);
  currentRole$ = this.authService.role$;

  sair() {
    this.authService.logout();
    this.router.navigate(['/login']);
  }
}