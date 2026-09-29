import { ChangeDetectionStrategy, Component } from '@angular/core';
import { DepartamentoCrudComponent } from '../components/departamento-crud/departamento-crud';
import { ConfiguracaoDepartamentoCrud } from '../departamentos.models';

@Component({
  selector: 'app-gerencias',
  standalone: true,
  imports: [DepartamentoCrudComponent],
  templateUrl: './gerencias.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GerenciasComponent {
  readonly config: ConfiguracaoDepartamentoCrud = {
    tipo: 'GERENCIA',
    titulo: 'Gerências',
    subtitulo: 'Unidades intermediárias vinculadas a uma diretoria.',
    rotuloNovo: 'Nova Gerência',
    rotuloEntidade: 'Gerência',
    rotuloPai: 'Diretoria',
    paiObrigatorio: true,
  };
}
