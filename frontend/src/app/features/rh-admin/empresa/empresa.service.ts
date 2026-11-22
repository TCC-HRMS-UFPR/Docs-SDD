import { normalizarCnpj } from '../../../core/forms/cnpj';
import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Empresa, EmpresaFormValue } from './empresa.models';

@Injectable({ providedIn: 'root' })
export class EmpresaService {
  private readonly http = inject(HttpClient);

  listarTodos(): Observable<Empresa[]> {
    return this.http.get<Empresa[]>('/api/empresas');
  }

  criar(value: EmpresaFormValue): Observable<Empresa> {
    return this.http.post<Empresa>('/api/empresas', this.normalizar(value));
  }

  atualizar(id: number, value: EmpresaFormValue): Observable<Empresa> {
    return this.http.put<Empresa>(`/api/empresas/${id}`, this.normalizar(value));
  }

  private normalizar(value: EmpresaFormValue): EmpresaFormValue {
    return {
      ...value,
      razaoSocial: value.razaoSocial.trim(),
      cnpjPrincipal: normalizarCnpj(value.cnpjPrincipal),
      enquadramentoTributario: value.enquadramentoTributario.trim(),
    };
  }
}
