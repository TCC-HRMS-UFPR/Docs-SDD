import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Cargo, CargoFormValue } from './cargos.models';

@Injectable({ providedIn: 'root' })
export class CargoService {
  private readonly http = inject(HttpClient);

  listarTodos(): Observable<Cargo[]> {
    return this.http.get<Cargo[]>('/api/cargos');
  }

  criar(value: CargoFormValue): Observable<Cargo> {
    return this.http.post<Cargo>('/api/cargos', this.normalizar(value));
  }

  atualizar(id: number, value: CargoFormValue): Observable<Cargo> {
    return this.http.put<Cargo>(`/api/cargos/${id}`, this.normalizar(value));
  }

  private normalizar(value: CargoFormValue): CargoFormValue {
    return {
      ...value,
      titulo: value.titulo.trim(),
      cbo: value.cbo.trim(),
    };
  }
}
