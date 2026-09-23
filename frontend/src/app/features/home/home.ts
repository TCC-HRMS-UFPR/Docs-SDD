import { Component, inject } from '@angular/core';
import { AsyncPipe } from '@angular/common';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [AsyncPipe],
  templateUrl: './home.html'
})
export class HomeComponent {
  private authService = inject(AuthService);

  readonly role$ = this.authService.role$;
}
