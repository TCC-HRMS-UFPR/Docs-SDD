import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map, timeout } from 'rxjs';

interface ViaCepResponse {
  erro?: boolean;
  logradouro?: string;
  bairro?: string;
  localidade?: string;
  uf?: string;
}

export interface EnderecoCep {
  logradouro: string;
  bairro: string;
  cidade: string;
  uf: string;
}

@Injectable({ providedIn: 'root' })
export class ViaCepService {
  private readonly http = inject(HttpClient);

  buscar(cep: string): Observable<EnderecoCep | null> {
    return this.http.get<ViaCepResponse>(`https://viacep.com.br/ws/${cep}/json/`).pipe(
      timeout(5000),
      map((response) => {
        if (response.erro) {
          return null;
        }

        return {
          logradouro: response.logradouro?.trim() ?? '',
          bairro: response.bairro?.trim() ?? '',
          cidade: response.localidade?.trim() ?? '',
          uf: response.uf?.trim() ?? '',
        };
      }),
    );
  }
}
