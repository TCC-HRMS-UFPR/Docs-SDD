import { Injectable } from '@angular/core';
import { BehaviorSubject, map, Observable } from 'rxjs';
import { expandirPerfis, Perfil, perfilDeRoleLegada, temPerfil } from '../auth/roles';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private roleSubject = new BehaviorSubject<string>(localStorage.getItem('role') || '');
  role$ = this.roleSubject.asObservable();

  /** Perfis efetivos do usuário logado (principal + herdados). */
  readonly perfisEfetivos$: Observable<Perfil[]> = this.role$.pipe(
    map((role) => {
      const perfil = perfilDeRoleLegada(role);
      return perfil ? expandirPerfis(perfil) : [];
    })
  );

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

  logout() {
    localStorage.removeItem('token');
    localStorage.removeItem('role');
    this.roleSubject.next('');
  }

  isAuthenticated(): boolean {
    return !!localStorage.getItem('token');
  }

  /** Perfil principal atual (normalizado) ou null se deslogado. */
  perfilAtual(): Perfil | null {
    return perfilDeRoleLegada(this.roleSubject.value);
  }

  /** Perfis efetivos (principal + herdados) do usuário atual. */
  perfisEfetivos(): Perfil[] {
    const perfil = this.perfilAtual();
    return perfil ? expandirPerfis(perfil) : [];
  }

  /** Verifica se o usuário tem ao menos um dos perfis exigidos (considera herança). */
  temAlgumDosPerfis(exigidos: Perfil[]): boolean {
    return temPerfil(this.perfisEfetivos(), exigidos);
  }
}