import { Injectable } from '@angular/core';
import { BehaviorSubject } from 'rxjs';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private roleSubject = new BehaviorSubject<string>(localStorage.getItem('role') || '');
  role$ = this.roleSubject.asObservable();

  login(email: string) {
    localStorage.setItem('token', 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.mock');
    
    // Perfil padrão mockado
    let initialRole = 'Perfil Funcionário';
    
    if (email.includes('gestor.rh')) {
      initialRole = 'Perfil Gestor de RH';
    } else if (email.includes('rh')) {
      initialRole = 'Funcionário de RH';
    } else if (email.includes('gestor')) {
      initialRole = 'Perfil Gestor';
    }
    
    this.updateRole(initialRole);
    return true;
  }

  updateRole(newRole: string) {
    localStorage.setItem('role', newRole);
    this.roleSubject.next(newRole);
  }

  hasRhAccess(): boolean {
    return ['Funcionário de RH', 'Perfil Gestor de RH'].includes(this.roleSubject.value);
  }

  logout() {
    localStorage.removeItem('token');
    localStorage.removeItem('role');
    this.roleSubject.next('');
  }

  isAuthenticated(): boolean {
    return !!localStorage.getItem('token');
  }
}
