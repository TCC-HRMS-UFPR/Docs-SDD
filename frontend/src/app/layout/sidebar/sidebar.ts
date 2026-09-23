import { Component, inject } from '@angular/core';
import { AsyncPipe } from '@angular/common';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { map } from 'rxjs';
import { AuthService } from '../../core/services/auth.service';
import { filtrarMenu } from '../../core/navigation/menu';

@Component({
  selector: 'app-sidebar',
  standalone: true,
  imports: [AsyncPipe, RouterLink, RouterLinkActive],
  templateUrl: './sidebar.html'
})
export class SidebarComponent {
  private authService = inject(AuthService);
  private router = inject(Router);

  readonly secoes$ = this.authService.perfisEfetivos$.pipe(
    map((perfis) => filtrarMenu(perfis))
  );

  sair() {
    this.authService.logout();
    this.router.navigate(['/login']);
  }
}
