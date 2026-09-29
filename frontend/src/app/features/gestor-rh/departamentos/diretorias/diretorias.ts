import { ChangeDetectionStrategy, Component } from '@angular/core';
import { DepartamentoCrudComponent } from '../components/departamento-crud/departamento-crud';
import { ConfiguracaoDepartamentoCrud } from '../departamentos.models';

@Component({
  selector: 'app-diretorias',
  standalone: true,
  imports: [DepartamentoCrudComponent],
  templateUrl: './diretorias.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DiretoriasComponent {
  readonly config: ConfiguracaoDepartamentoCrud = {
    tipo: 'DIRETORIA',
    titulo: 'Diretorias',
    subtitulo: 'Nível superior da estrutura organizacional.',
    rotuloNovo: 'Nova Diretoria',
    rotuloEntidade: 'Diretoria',
    rotuloPai: null,
    paiObrigatorio: false,
  };
}
