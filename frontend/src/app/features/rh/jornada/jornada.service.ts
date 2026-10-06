import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { JornadaTrabalho, JornadaTrabalhoFormValue } from './jornada.models';

@Injectable({ providedIn: 'root' })
export class JornadaTrabalhoService {
  private readonly http = inject(HttpClient);

  listarTodas(): Observable<JornadaTrabalho[]> {
    return this.http.get<JornadaTrabalho[]>('/api/jornadas-trabalho');
  }

  criar(value: JornadaTrabalhoFormValue): Observable<JornadaTrabalho> {
    return this.http.post<JornadaTrabalho>('/api/jornadas-trabalho', this.normalizar(value));
  }

  atualizar(id: number, value: JornadaTrabalhoFormValue): Observable<JornadaTrabalho> {
    return this.http.put<JornadaTrabalho>(`/api/jornadas-trabalho/${id}`, this.normalizar(value));
  }

  private normalizar(value: JornadaTrabalhoFormValue): JornadaTrabalhoFormValue {
    return { ...value, descricao: value.descricao.trim() };
  }
}
