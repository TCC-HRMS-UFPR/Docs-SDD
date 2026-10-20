import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map, shareReplay } from 'rxjs';

interface FotoEmUso {
  referencias: number;
  url?: string;
  imagem$: Observable<string | null>;
}

@Injectable({ providedIn: 'root' })
export class FotosColaboradoresService {
  private readonly http = inject(HttpClient);
  private readonly fotos = new Map<string, FotoEmUso>();

  obter(id: number, versao: string) {
    const chave = `${id}:${versao}`;
    let foto = this.fotos.get(chave);
    if (!foto) {
      const nova: FotoEmUso = {
        referencias: 0,
        imagem$: this.http
          .get(`/api/colaboradores/${id}/foto`, { responseType: 'blob', params: { versao } })
          .pipe(
            map((blob) => {
              if (!blob.size || blob.type !== 'image/png') return null;
              nova.url = URL.createObjectURL(blob);
              return nova.url;
            }),
            shareReplay({ bufferSize: 1, refCount: true }),
          ),
      };
      foto = nova;
      this.fotos.set(chave, foto);
    }
    const emUso = foto;
    emUso.referencias++;
    let liberada = false;
    return {
      imagem$: emUso.imagem$,
      liberar: () => {
        if (liberada) return;
        liberada = true;
        if (--emUso.referencias === 0) {
          if (emUso.url) URL.revokeObjectURL(emUso.url);
          this.fotos.delete(chave);
        }
      },
    };
  }
}
