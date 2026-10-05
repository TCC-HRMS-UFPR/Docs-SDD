import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { CardModule } from 'primeng/card';

import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [CommonModule, CardModule],
  templateUrl: './home.html',
})
export class HomeComponent {
  private readonly authService = inject(AuthService);

  readonly currentRole$ = this.authService.role$;
}
