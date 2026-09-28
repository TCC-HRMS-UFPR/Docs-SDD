import { Component, inject } from '@angular/core';
import { AsyncPipe } from '@angular/common';
import { RouterLink, RouterLinkActive } from '@angular/router';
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

  readonly secoes$ = this.authService.perfisEfetivos$.pipe(
    map((perfis) => filtrarMenu(perfis))
  );

  sair(): void {
    void this.authService.logout();
  }
}
