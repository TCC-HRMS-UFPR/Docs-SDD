import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export type Sexo = 'MASCULINO' | 'FEMININO';

export type EstadoCivil = 'SOLTEIRO' | 'CASADO' | 'DIVORCIADO' | 'VIUVO' | 'SEPARADO';

export interface CriarAdmissaoRequest {
  nomeCompleto: string;
  cpf: string;
  dataNascimento: string;
  sexo: Sexo;
  estadoCivil: EstadoCivil;
  cep: string;
  logradouro: string;
  numero: string;
  complemento: string | null;
  bairro: string;
  cidade: string;
  uf: string;
}

export interface AdmissaoCriadaResponse {
  id: number;
  status: 'ADMISSAO_EM_ANDAMENTO';
}

export interface AdmissaoCanceladaResponse {
  id: number;
  status: 'CANCELADA';
}

interface DisponibilidadeCpfResponse {
  disponivel: boolean;
}

@Injectable({ providedIn: 'root' })
export class AdmissaoApiService {
  private readonly http = inject(HttpClient);

  verificarDisponibilidadeCpf(cpf: string): Observable<DisponibilidadeCpfResponse> {
    return this.http.get<DisponibilidadeCpfResponse>('/api/admissoes/disponibilidade-cpf', {
      params: { cpf },
    });
  }

  criar(dados: CriarAdmissaoRequest): Observable<AdmissaoCriadaResponse> {
    return this.http.post<AdmissaoCriadaResponse>('/api/admissoes', dados);
  }

  cancelar(id: number): Observable<AdmissaoCanceladaResponse> {
    return this.http.post<AdmissaoCanceladaResponse>(`/api/admissoes/${id}/cancelamento`, {});
  }
}
