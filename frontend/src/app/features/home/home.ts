import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';

import { ItemMenu, filtrarMenu } from '../../core/navigation/menu';
import { AuthService } from '../../core/services/auth.service';

interface SecaoAtalhos {
  titulo: string;
  itens: ItemMenu[];
}

/** Página inicial (RF004): atalhos para o que o perfil pode usar, com a mesma regra do menu lateral. */
@Component({
  selector: 'app-home',
  imports: [CommonModule, RouterLink],
  templateUrl: './home.html',
})
export class HomeComponent {
  private readonly authService = inject(AuthService);

  readonly currentRole$ = this.authService.role$;
  readonly secoes: SecaoAtalhos[] = filtrarMenu(this.authService.perfisEfetivos())
    .map((secao) => ({
      titulo: secao.titulo,
      itens: secao.itens.filter((item) => item.rota !== '/dashboard'),
    }))
    .filter((secao) => secao.itens.length > 0);
}
