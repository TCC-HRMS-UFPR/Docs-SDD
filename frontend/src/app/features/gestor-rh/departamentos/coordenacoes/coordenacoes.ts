import { ChangeDetectionStrategy, Component } from '@angular/core';
import { DepartamentoCrudComponent } from '../components/departamento-crud/departamento-crud';
import { ConfiguracaoDepartamentoCrud } from '../departamentos.models';

@Component({
  selector: 'app-coordenacoes',
  standalone: true,
  imports: [DepartamentoCrudComponent],
  templateUrl: './coordenacoes.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CoordenacoesComponent {
  readonly config: ConfiguracaoDepartamentoCrud = {
    tipo: 'COORDENACAO',
    titulo: 'Coordenações',
    subtitulo: 'Unidades operacionais vinculadas a uma gerência.',
    rotuloNovo: 'Nova Coordenação',
    rotuloEntidade: 'Coordenação',
    rotuloPai: 'Gerência',
    paiObrigatorio: true,
  };
}
