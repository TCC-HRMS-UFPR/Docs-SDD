import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { SidebarComponent } from '../../layout/sidebar/sidebar';

@Component({
  selector: 'app-admissao-dependentes',
  imports: [SidebarComponent],
  templateUrl: './admissao-dependentes.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdmissaoDependentesComponent {
  readonly admissaoId = inject(ActivatedRoute).snapshot.paramMap.get('id');
}
