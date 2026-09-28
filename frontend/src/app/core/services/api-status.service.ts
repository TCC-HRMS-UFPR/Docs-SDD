import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

export interface ApiStatusResponse {
  status: 'UP';
}

@Injectable({ providedIn: 'root' })
export class ApiStatusService {
  private readonly http = inject(HttpClient);

  check(): Observable<ApiStatusResponse> {
    return this.http.get<ApiStatusResponse>('/api/status');
  }
}
