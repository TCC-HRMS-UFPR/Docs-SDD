import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Perfil } from '../auth/roles';

export interface CredencialConta {
  id: string;
  type: 'otp' | 'webauthn' | 'webauthn-passwordless';
  userLabel: string | null;
  createdDate: number | null;
}
export interface PerfisColaborador {
  colaboradorId: number;
  perfisDiretos: string[];
  perfisEfetivos: string[];
  perfisAdministraveis: Perfil[];
  podeAlterar: boolean;
}
@Injectable({ providedIn: 'root' })
export class IdentidadeApiService {
  private readonly http = inject(HttpClient);
  credenciais() {
    return this.http.get<CredencialConta[]>('/api/conta/credenciais');
  }
  perfis(id: number) {
    return this.http.get<PerfisColaborador>(`/api/colaboradores/${id}/perfis`);
  }
  alterarPerfil(id: number, perfil: Perfil, atribuir: boolean) {
    const url = `/api/colaboradores/${id}/perfis/${encodeURIComponent(perfil)}`;
    return atribuir
      ? this.http.put<PerfisColaborador>(url, {})
      : this.http.delete<PerfisColaborador>(url);
  }
}
