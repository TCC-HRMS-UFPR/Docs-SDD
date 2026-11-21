import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

// Formatos de ConfiguracaoFolhaContratoResponse e afins (backend modulo/colaboradores/DTO).
export interface EntradaContratualResponse {
  id: number;
  idVariavel: number;
  nomeVariavel: string;
  valor: number;
}

export interface AssociacaoCalculoContratualResponse {
  id: number;
  idCalculo: number;
  nomeCalculo: string;
}

export interface ConfiguracaoFolhaContratoResponse {
  matricula: string;
  entradasContratuais: EntradaContratualResponse[];
  associacoesCalculo: AssociacaoCalculoContratualResponse[];
}

/** Valores e cálculos da folha no contrato vigente do colaborador (RF024). */
@Injectable({ providedIn: 'root' })
export class ConfiguracaoFolhaContratoService {
  private readonly http = inject(HttpClient);

  buscar(colaboradorId: number): Observable<ConfiguracaoFolhaContratoResponse> {
    return this.http.get<ConfiguracaoFolhaContratoResponse>(this.base(colaboradorId));
  }

  adicionarEntrada(
    colaboradorId: number,
    idVariavel: number,
    valor: number,
  ): Observable<EntradaContratualResponse> {
    return this.http.post<EntradaContratualResponse>(
      `${this.base(colaboradorId)}/entradas-contratuais`,
      { idVariavel, valor },
    );
  }

  /** Se o valor já entrou numa folha, o backend cria uma linha nova: o id devolvido muda. */
  alterarEntrada(
    colaboradorId: number,
    idEntrada: number,
    valor: number,
  ): Observable<EntradaContratualResponse> {
    return this.http.patch<EntradaContratualResponse>(
      `${this.base(colaboradorId)}/entradas-contratuais/${idEntrada}`,
      { valor },
    );
  }

  removerEntrada(colaboradorId: number, idEntrada: number): Observable<void> {
    return this.http.delete<void>(`${this.base(colaboradorId)}/entradas-contratuais/${idEntrada}`);
  }

  associarCalculo(
    colaboradorId: number,
    idCalculo: number,
  ): Observable<AssociacaoCalculoContratualResponse> {
    return this.http.post<AssociacaoCalculoContratualResponse>(
      `${this.base(colaboradorId)}/associacoes-calculo`,
      { idCalculo },
    );
  }

  removerAssociacao(colaboradorId: number, idAssociacao: number): Observable<void> {
    return this.http.delete<void>(
      `${this.base(colaboradorId)}/associacoes-calculo/${idAssociacao}`,
    );
  }

  private base(colaboradorId: number): string {
    return `/api/colaboradores/${colaboradorId}/contrato/configuracao-folha`;
  }
}
