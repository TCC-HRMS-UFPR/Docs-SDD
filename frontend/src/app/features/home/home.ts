import { Component, inject, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { take } from 'rxjs';
import { ButtonModule } from 'primeng/button';
import { CardModule } from 'primeng/card';
import { TagModule } from 'primeng/tag';
import { AuthService } from '../../core/services/auth.service';
import { ApiStatusService } from '../../core/services/api-status.service';
import { SidebarComponent } from '../../layout/sidebar/sidebar';

type ApiConnectionState = 'loading' | 'online' | 'offline';

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [CommonModule, ButtonModule, CardModule, TagModule, SidebarComponent],
  templateUrl: './home.html',
})
export class HomeComponent implements OnInit {
  private authService = inject(AuthService);
  private apiStatusService = inject(ApiStatusService);

  currentRole$ = this.authService.role$;
  readonly apiConnectionState = signal<ApiConnectionState>('loading');

  ngOnInit(): void {
    this.checkApiStatus();
  }

  checkApiStatus(): void {
    this.apiConnectionState.set('loading');

    this.apiStatusService
      .check()
      .pipe(take(1))
      .subscribe({
        next: ({ status }) => {
          this.apiConnectionState.set(status === 'UP' ? 'online' : 'offline');
        },
        error: () => {
          this.apiConnectionState.set('offline');
        },
      });
  }

  apiStatusLabel(): string {
    switch (this.apiConnectionState()) {
      case 'online':
        return 'Conectado';
      case 'offline':
        return 'Indisponível';
      default:
        return 'Conectando';
    }
  }

  apiStatusSeverity(): 'success' | 'danger' | 'info' {
    switch (this.apiConnectionState()) {
      case 'online':
        return 'success';
      case 'offline':
        return 'danger';
      default:
        return 'info';
    }
  }

  apiStatusMessage(): string {
    switch (this.apiConnectionState()) {
      case 'online':
        return 'O backend respondeu com status UP.';
      case 'offline':
        return 'Não foi possível consultar o backend.';
      default:
        return 'Consultando o backend…';
    }
  }
}
