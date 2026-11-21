import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import {
  CompetenciaRequest,
  CompetenciaResponse,
  EntradaColaboradorRequest,
  FLUXO_FOLHA,
  FolhaPagamentoResponse,
  Mes,
  MinhaCompetenciaResponse,
  StatusCompetencia,
  TipoVariavel,
  UploadDetalheResponse,
  UploadResponse,
  VariavelRequest,
  VariavelResponse,
  anoMes,
} from './folha-api.models';

type Competencia = { ano: number; mes: Mes };

/** Chamadas à API da folha de pagamento (fluxo FOLHA_PAGAMENTO). */
@Injectable({ providedIn: 'root' })
export class FolhaApiService {
  private readonly http = inject(HttpClient);
  private readonly base = `/api/fluxos-calculo/${FLUXO_FOLHA}`;

  listarCompetencias(): Observable<CompetenciaResponse[]> {
    return this.http.get<CompetenciaResponse[]>(`${this.base}/competencias`);
  }

  buscarCompetencia(competencia: Competencia): Observable<CompetenciaResponse> {
    return this.http.get<CompetenciaResponse>(this.competencia(competencia));
  }

  criarCompetencia(request: CompetenciaRequest): Observable<CompetenciaResponse> {
    return this.http.post<CompetenciaResponse>(`${this.base}/competencias`, request);
  }

  excluirCompetencia(competencia: Competencia): Observable<void> {
    return this.http.delete<void>(this.competencia(competencia));
  }

  /**
   * O backend escolhe a transição: fechar, reabrir, publicar ou despublicar.
   * A justificativa só vale para a reabertura (FECHADA → CALCULADA).
   */
  alterarStatus(
    competencia: Competencia,
    status: StatusCompetencia,
    justificativa?: string,
  ): Observable<CompetenciaResponse> {
    const corpo = justificativa === undefined ? { status } : { status, justificativa };
    return this.http.patch<CompetenciaResponse>(this.competencia(competencia), corpo);
  }

  selecionarUpload(competencia: Competencia, idUpload: number): Observable<CompetenciaResponse> {
    return this.http.put<CompetenciaResponse>(`${this.competencia(competencia)}/upload-utilizado`, {
      idUpload,
    });
  }

  listarVariaveis(tipo?: TipoVariavel): Observable<VariavelResponse[]> {
    const params: Record<string, string> = tipo ? { tipo } : {};
    return this.http.get<VariavelResponse[]>(`${this.base}/variaveis`, { params });
  }

  criarVariavel(request: VariavelRequest): Observable<VariavelResponse> {
    return this.http.post<VariavelResponse>(`${this.base}/variaveis`, request);
  }

  /** Renomear reescreve as referências nas expressões dependentes (backend). */
  atualizarVariavel(id: number, request: VariavelRequest): Observable<VariavelResponse> {
    return this.http.put<VariavelResponse>(`${this.base}/variaveis/${id}`, request);
  }

  excluirVariavel(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/variaveis/${id}`);
  }

  alternarObrigatoriedade(id: number): Observable<VariavelResponse> {
    return this.http.patch<VariavelResponse>(`${this.base}/variaveis/${id}/obrigatoriedade`, null);
  }

  enviarUpload(
    competencia: Competencia,
    itens: EntradaColaboradorRequest[],
  ): Observable<UploadResponse> {
    return this.http.post<UploadResponse>(`${this.competencia(competencia)}/uploads`, itens);
  }

  listarUploads(competencia: Competencia): Observable<UploadResponse[]> {
    return this.http.get<UploadResponse[]>(`${this.competencia(competencia)}/uploads`);
  }

  buscarUpload(competencia: Competencia, idUpload: number): Observable<UploadDetalheResponse> {
    return this.http.get<UploadDetalheResponse>(
      `${this.competencia(competencia)}/uploads/${idUpload}`,
    );
  }

  listarFolhas(competencia: Competencia, idUpload: number): Observable<FolhaPagamentoResponse[]> {
    return this.http.get<FolhaPagamentoResponse[]>(
      `${this.competencia(competencia)}/uploads/${idUpload}/folhas`,
    );
  }

  buscarFolha(
    competencia: Competencia,
    idUpload: number,
    matricula: string,
  ): Observable<FolhaPagamentoResponse> {
    return this.http.get<FolhaPagamentoResponse>(
      `${this.competencia(competencia)}/uploads/${idUpload}/folhas/${encodeURIComponent(matricula)}`,
    );
  }

  /** Competências publicadas do próprio usuário; o backend identifica o colaborador pelo token. */
  listarMinhasCompetencias(): Observable<MinhaCompetenciaResponse[]> {
    return this.http.get<MinhaCompetenciaResponse[]>('/api/eu/minhas-folhas/competencias');
  }

  buscarMinhasFolhas(competencia: Competencia): Observable<FolhaPagamentoResponse[]> {
    return this.http.get<FolhaPagamentoResponse[]>(
      `/api/eu/minhas-folhas/competencias/${anoMes(competencia)}`,
    );
  }

  private competencia(competencia: Competencia): string {
    return `${this.base}/competencias/${anoMes(competencia)}`;
  }
}
