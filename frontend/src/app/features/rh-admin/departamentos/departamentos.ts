import { ChangeDetectionStrategy, Component } from '@angular/core';
import { TabsModule } from 'primeng/tabs';
import { CoordenacoesComponent } from '../../gestor-rh/departamentos/coordenacoes/coordenacoes';
import { DiretoriasComponent } from '../../gestor-rh/departamentos/diretorias/diretorias';
import { GerenciasComponent } from '../../gestor-rh/departamentos/gerencias/gerencias';

@Component({
  selector: 'app-departamentos',
  standalone: true,
  imports: [TabsModule, DiretoriasComponent, GerenciasComponent, CoordenacoesComponent],
  templateUrl: './departamentos.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DepartamentosComponent {}
