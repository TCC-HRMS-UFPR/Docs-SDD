import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  ViewEncapsulation,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { FCanvasComponent, FFlowModule, FZoomDirective } from '@foblex/flow';
import { DialogModule } from 'primeng/dialog';
import { ProgressSpinnerModule } from 'primeng/progressspinner';
import {
  OrganogramaApiService,
  OrganogramaDados,
  ColaboradorInstitucional,
} from './organograma-api.service';
import { montarOrganograma } from './organograma-estrutura';
import { ColaboradorAvatarComponent } from '../../../core/components/colaborador-avatar';

@Component({
  selector: 'app-organograma',
  standalone: true,
  imports: [
    FormsModule,
    FFlowModule,
    DialogModule,
    ProgressSpinnerModule,
    ColaboradorAvatarComponent,
  ],
  templateUrl: './organograma.html',
  styleUrl: './organograma.css',
  encapsulation: ViewEncapsulation.None,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class OrganogramaComponent implements OnInit {
  private readonly api = inject(OrganogramaApiService);
  private readonly destroyRef = inject(DestroyRef);
  readonly canvas = viewChild(FCanvasComponent);
  readonly zoom = viewChild(FZoomDirective);
  readonly dados = signal<OrganogramaDados>({ departamentos: [], colaboradores: [] });
  readonly carregando = signal(true);
  readonly erro = signal('');
  readonly busca = signal('');
  readonly unidade = signal(0);
  readonly departamento = signal(0);
  readonly cargo = signal(0);
  readonly lista = signal(false);
  readonly recolhidos = signal<ReadonlySet<number>>(new Set());
  readonly posicoes = signal<ReadonlyMap<number, { x: number; y: number }>>(new Map());
  readonly perfilAlvo = signal<number | null>(null);
  readonly perfil = signal<ColaboradorInstitucional | null>(null);
  readonly erroPerfil = signal('');
  readonly grafo = computed(() =>
    montarOrganograma(
      this.dados(),
      {
        busca: this.busca(),
        unidade: this.unidade(),
        departamento: this.departamento(),
        cargo: this.cargo(),
      },
      this.recolhidos(),
      this.posicoes(),
    ),
  );
  readonly unidades = computed(() =>
    [
      ...new Map(
        this.dados().departamentos.map((d) => [
          d.estabelecimentoId,
          { id: d.estabelecimentoId, nome: `${d.estabelecimento} · ${d.empresa}` },
        ]),
      ).values(),
    ].sort((a, b) => a.nome.localeCompare(b.nome, 'pt-BR')),
  );
  readonly departamentos = computed(() =>
    this.dados().departamentos.filter(
      (d) => !this.unidade() || d.estabelecimentoId === this.unidade(),
    ),
  );
  readonly cargos = computed(() =>
    [
      ...new Map(
        this.dados().colaboradores.map((p) => [p.cargoId, { id: p.cargoId, nome: p.cargo }]),
      ).values(),
    ].sort((a, b) => a.nome.localeCompare(b.nome, 'pt-BR')),
  );
  private ajustarAoRenderizar = true;
  private origemPerfil: HTMLElement | null = null;

  ngOnInit(): void {
    this.carregar();
  }

  carregar(): void {
    this.carregando.set(true);
    this.erro.set('');
    this.api
      .consultar()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (dados) => {
          this.dados.set(dados);
          const pais = new Map(dados.departamentos.map((d) => [d.id, d.departamentoPaiId]));
          this.recolhidos.set(
            new Set(
              dados.departamentos
                .filter(
                  (d) => d.departamentoPaiId !== null && pais.get(d.departamentoPaiId) != null,
                )
                .map((d) => d.id),
            ),
          );
          this.posicoes.set(new Map());
          this.ajustarAoRenderizar = true;
          this.carregando.set(false);
        },
        error: (erro: unknown) => {
          this.erro.set(this.mensagemErro(erro));
          this.carregando.set(false);
        },
      });
  }

  filtrar(campo: 'busca' | 'unidade' | 'departamento' | 'cargo', valor: string | number): void {
    if (campo === 'busca') this.busca.set(String(valor));
    else this[campo].set(Number(valor));
    if (campo === 'unidade') this.departamento.set(0);
    this.posicoes.set(new Map());
    this.ajustarAoRenderizar = true;
  }

  limparFiltros(): void {
    this.busca.set('');
    this.unidade.set(0);
    this.departamento.set(0);
    this.cargo.set(0);
    this.posicoes.set(new Map());
    this.ajustarAoRenderizar = true;
  }

  alternarRamo(id: number): void {
    const recolhidos = new Set(this.recolhidos());
    if (!recolhidos.delete(id)) recolhidos.add(id);
    this.recolhidos.set(recolhidos);
    this.posicoes.set(new Map());
    this.ajustarAoRenderizar = true;
  }

  mover(id: number, posicao: { x: number; y: number }): void {
    this.posicoes.update((atuais) => new Map(atuais).set(id, posicao));
  }

  organizar(): void {
    this.posicoes.set(new Map());
    this.ajustarAoRenderizar = true;
  }

  renderizado(): void {
    if (this.ajustarAoRenderizar && this.grafo().nos.length) {
      this.canvas()?.fitToScreen({ x: 32, y: 32 }, false, false, 1);
      this.ajustarAoRenderizar = false;
    }
  }

  abrirPerfil(id: number, evento: Event): void {
    this.origemPerfil = evento.currentTarget as HTMLElement;
    this.perfilAlvo.set(id);
    this.perfil.set(null);
    this.erroPerfil.set('');
    this.api
      .perfil(id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (perfil) => {
          if (this.perfilAlvo() === id) this.perfil.set(perfil);
        },
        error: (erro: unknown) => {
          if (this.perfilAlvo() === id) this.erroPerfil.set(this.mensagemErro(erro));
        },
      });
  }

  restaurarFocoPerfil(): void {
    this.origemPerfil?.focus();
    this.origemPerfil = null;
  }

  private mensagemErro(erro: unknown): string {
    if (erro instanceof HttpErrorResponse && erro.status === 403)
      return 'Seu perfil não permite consultar estas informações.';
    if (erro instanceof HttpErrorResponse && erro.status === 404)
      return 'O colaborador não está disponível no organograma.';
    return 'Não foi possível carregar as informações. Tente novamente.';
  }
}
