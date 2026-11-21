import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MessageModule } from 'primeng/message';
import { TableModule } from 'primeng/table';

import { AuthService } from '../../../core/services/auth.service';
import {
  ColaboradorInstitucional,
  OrganogramaApiService,
  OrganogramaDados,
} from '../organograma/organograma-api.service';

const PREFIXO_USERNAME = 'colaborador-';

/**
 * Colaboradores dos departamentos sob responsabilidade do gestor, incluindo os departamentos abaixo deles.
 * Usa só o organograma institucional, que todos os perfis já consultam.
 */
export function montarEquipe(
  dados: OrganogramaDados,
  gestorId: number,
): { departamentos: string[]; colaboradores: ColaboradorInstitucional[] } {
  const filhos = new Map<number, number[]>();
  for (const departamento of dados.departamentos) {
    if (departamento.departamentoPaiId !== null) {
      filhos.set(departamento.departamentoPaiId, [
        ...(filhos.get(departamento.departamentoPaiId) ?? []),
        departamento.id,
      ]);
    }
  }
  const sob = new Set<number>();
  const pendentes = dados.departamentos
    .filter((departamento) => departamento.gestorResponsavelId === gestorId)
    .map((departamento) => departamento.id);
  while (pendentes.length) {
    const id = pendentes.pop()!;
    if (!sob.has(id)) {
      sob.add(id);
      pendentes.push(...(filhos.get(id) ?? []));
    }
  }
  return {
    departamentos: dados.departamentos.filter((d) => sob.has(d.id)).map((d) => d.nome),
    colaboradores: dados.colaboradores
      .filter((c) => c.id !== gestorId && sob.has(c.departamentoId))
      .sort((a, b) => a.departamento.localeCompare(b.departamento) || a.nomeCompleto.localeCompare(b.nomeCompleto)),
  };
}

@Component({
  selector: 'app-equipe',
  imports: [MessageModule, TableModule],
  templateUrl: './equipe.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EquipeComponent {
  private readonly auth = inject(AuthService);
  readonly departamentos = signal<string[]>([]);
  readonly colaboradores = signal<ColaboradorInstitucional[]>([]);
  readonly carregando = signal(true);
  readonly aviso = signal('');

  constructor() {
    inject(OrganogramaApiService)
      .consultar()
      .pipe(takeUntilDestroyed(inject(DestroyRef)))
      .subscribe({
        next: (dados) => {
          this.carregando.set(false);
          const gestor = this.identificarGestor(dados);
          if (!gestor) {
            this.aviso.set('Não foi possível localizar o seu cadastro no organograma.');
            return;
          }
          const equipe = montarEquipe(dados, gestor.id);
          this.departamentos.set(equipe.departamentos);
          this.colaboradores.set(equipe.colaboradores);
          if (!equipe.departamentos.length) {
            this.aviso.set('Você não é responsável por nenhum departamento.');
          }
        },
        error: () => {
          this.carregando.set(false);
          this.aviso.set('Não foi possível carregar o organograma.');
        },
      });
  }

  /** Só para exibição: localiza o próprio cadastro pelo username e confere o nome da conta. */
  private identificarGestor(dados: OrganogramaDados): ColaboradorInstitucional | null {
    const username = this.auth.usernameAtual() ?? '';
    const id = Number(username.slice(PREFIXO_USERNAME.length));
    const nome = this.auth.nomeAtual();
    const encontrado = username.startsWith(PREFIXO_USERNAME)
      ? dados.colaboradores.find((colaborador) => colaborador.id === id)
      : undefined;
    return encontrado && (!nome || encontrado.nomeCompleto === nome) ? encontrado : null;
  }
}
