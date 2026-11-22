import { normalizarCnpj } from '../../../core/forms/cnpj';
import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { EmpresaOpcao, Estabelecimento, EstabelecimentoFormValue } from './estabelecimentos.models';

@Injectable({ providedIn: 'root' })
export class EstabelecimentoService {
  private readonly http = inject(HttpClient);

  listarTodos(): Observable<Estabelecimento[]> {
    return this.http.get<Estabelecimento[]>('/api/estabelecimentos');
  }

  listarEmpresas(): Observable<EmpresaOpcao[]> {
    return this.http.get<EmpresaOpcao[]>('/api/empresas');
  }

  buscarPorId(id: number): Observable<Estabelecimento> {
    return this.http.get<Estabelecimento>(`/api/estabelecimentos/${id}`);
  }

  criar(value: EstabelecimentoFormValue): Observable<Estabelecimento> {
    return this.http.post<Estabelecimento>('/api/estabelecimentos', this.normalizar(value));
  }

  atualizar(id: number, value: EstabelecimentoFormValue): Observable<Estabelecimento> {
    return this.http.put<Estabelecimento>(`/api/estabelecimentos/${id}`, this.normalizar(value));
  }

  private normalizar(value: EstabelecimentoFormValue): EstabelecimentoFormValue {
    return {
      nomeEstabelecimento: value.nomeEstabelecimento.trim(),
      cnpj: normalizarCnpj(value.cnpj),
      empresaId: value.empresaId,
    };
  }
}
