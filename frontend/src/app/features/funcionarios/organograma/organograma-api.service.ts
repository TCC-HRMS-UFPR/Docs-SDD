import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';

export interface DepartamentoInstitucional {
  id: number;
  nome: string;
  departamentoPaiId: number | null;
  gestorResponsavelId: number | null;
  gestorResponsavel: string | null;
  estabelecimentoId: number;
  estabelecimento: string;
  empresa: string;
}

export interface ColaboradorInstitucional {
  fotoVersao?: string | null;
  id: number;
  nomeCompleto: string;
  cargoId: number;
  cargo: string;
  departamentoId: number;
  departamento: string;
  estabelecimentoId: number;
  estabelecimento: string;
  empresa: string;
  centroCusto: string;
}

export interface OrganogramaDados {
  departamentos: DepartamentoInstitucional[];
  colaboradores: ColaboradorInstitucional[];
}

@Injectable({ providedIn: 'root' })
export class OrganogramaApiService {
  private readonly http = inject(HttpClient);

  consultar() {
    return this.http.get<OrganogramaDados>('/api/organograma');
  }

  perfil(id: number) {
    return this.http.get<ColaboradorInstitucional>(`/api/organograma/colaboradores/${id}`);
  }
}
