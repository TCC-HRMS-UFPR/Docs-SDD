import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { AuthService } from '../../core/services/auth.service';
import { SidebarComponent } from '../../layout/sidebar/sidebar'; 

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [CommonModule, SidebarComponent], 
  templateUrl: './home.html'
})
export class HomeComponent {
  private authService = inject(AuthService);
  
  currentRole$ = this.authService.role$;
  
}