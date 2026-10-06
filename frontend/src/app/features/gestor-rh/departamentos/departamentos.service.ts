import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map, of } from 'rxjs';
import { ColaboradorAtivoResumoResponse } from '../../../core/services/colaboradores-api.service';
import { identificarTipoDepartamento } from './departamentos-hierarchy';
import {
  Departamento,
  DepartamentoFormValue,
  DepartamentoPaiOpcao,
  GestorOpcao,
  TipoDepartamento,
} from './departamentos.models';

@Injectable({ providedIn: 'root' })
export class DepartamentoService {
  private readonly http = inject(HttpClient);

  listarTodos(): Observable<Departamento[]> {
    return this.http.get<Departamento[]>('/api/departamentos');
  }

  listarPorTipo(tipo: TipoDepartamento): Observable<Departamento[]> {
    return this.listarTodos().pipe(
      map((registros) =>
        registros.filter((registro) => identificarTipoDepartamento(registro, registros) === tipo),
      ),
    );
  }

  listarGestores(): Observable<GestorOpcao[]> {
    return this.http.get<ColaboradorAtivoResumoResponse[]>('/api/colaboradores').pipe(
      map((colaboradores) =>
        colaboradores.map((colaborador) => ({
          id: colaborador.id,
          nome: colaborador.nomeCompleto,
        })),
      ),
    );
  }

  listarOpcoesPai(tipo: TipoDepartamento): Observable<DepartamentoPaiOpcao[]> {
    const tipoPai = tipo === 'GERENCIA' ? 'DIRETORIA' : tipo === 'COORDENACAO' ? 'GERENCIA' : null;

    if (!tipoPai) {
      return of([]);
    }

    return this.listarPorTipo(tipoPai).pipe(
      map((registros) =>
        registros.map((registro) => ({
          id: registro.id,
          nome: registro.nomeDepartamento,
          estabelecimentoId: registro.estabelecimentoId,
        })),
      ),
    );
  }

  buscarPorId(id: number): Observable<Departamento> {
    return this.http.get<Departamento>(`/api/departamentos/${id}`);
  }

  criar(tipo: TipoDepartamento, value: DepartamentoFormValue): Observable<Departamento> {
    return this.http.post<Departamento>('/api/departamentos', this.normalizar(tipo, value));
  }

  atualizar(
    id: number,
    tipo: TipoDepartamento,
    value: DepartamentoFormValue,
  ): Observable<Departamento> {
    return this.http.put<Departamento>(`/api/departamentos/${id}`, this.normalizar(tipo, value));
  }

  private normalizar(tipo: TipoDepartamento, value: DepartamentoFormValue): DepartamentoFormValue {
    return {
      nomeDepartamento: value.nomeDepartamento.trim(),
      centroCusto: value.centroCusto.trim(),
      estabelecimentoId: value.estabelecimentoId,
      departamentoPaiId: tipo === 'DIRETORIA' ? null : value.departamentoPaiId,
      gestorResponsavelId: value.gestorResponsavelId,
    };
  }
}
