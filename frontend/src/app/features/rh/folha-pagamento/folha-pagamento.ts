import { Component, inject } from '@angular/core';
import { AsyncPipe } from '@angular/common';
import { AuthService } from '../../../core/services/auth.service';
import { Perfil } from '../../../core/auth/roles';

@Component({
  selector: 'app-folha-pagamento',
  standalone: true,
  imports: [AsyncPipe],
  templateUrl: './folha-pagamento.html'
})
export class FolhaPagamentoComponent {
  private auth = inject(AuthService);

  readonly perfisEfetivos$ = this.auth.perfisEfetivos$;

  temPerfil(perfisEfetivos: Perfil[], perfil: Perfil): boolean {
    return perfisEfetivos.includes(perfil);
  }
}
