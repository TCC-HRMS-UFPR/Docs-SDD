import { Component, inject } from '@angular/core';
import { AsyncPipe } from '@angular/common';
import { RouterOutlet } from '@angular/router';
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

  readonly role$ = this.authService.role$;

  sair(): void {
    void this.authService.logout();
  }
}
