import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';
import { ButtonModule } from 'primeng/button';
import { MessageModule } from 'primeng/message';
import { SelectModule } from 'primeng/select';
import { InputTextModule } from 'primeng/inputtext';
import { Perfil, ROTULOS_PERFIS } from '../../../core/auth/roles';
import {
  ColaboradoresApiService,
  ColaboradorAtivoResumoResponse,
} from '../../../core/services/colaboradores-api.service';
import {
  IdentidadeApiService,
  PerfisColaborador,
} from '../../../core/services/identidade-api.service';

@Component({
  selector: 'app-permissoes',
  imports: [FormsModule, ButtonModule, MessageModule, SelectModule, InputTextModule],
  templateUrl: './permissoes.html',
})
export class PermissoesComponent implements OnInit {
  private readonly colaboradoresApi = inject(ColaboradoresApiService);
  private readonly api = inject(IdentidadeApiService);
  private readonly destroyRef = inject(DestroyRef);
  readonly colaboradores = signal<ColaboradorAtivoResumoResponse[]>([]);
  readonly perfis = signal<PerfisColaborador | null>(null);
  readonly carregando = signal(false);
  readonly salvando = signal(false);
  readonly erro = signal('');
  readonly sucesso = signal('');
  selecionado: number | null = null;
  busca = '';

  ngOnInit(): void {
    this.buscar();
  }
  rotulo(perfil: string): string {
    return ROTULOS_PERFIS[perfil as Perfil] ?? perfil;
  }
  buscar(): void {
    this.erro.set('');
    this.sucesso.set('');
    this.perfis.set(null);
    this.selecionado = null;
    this.carregando.set(true);
    this.colaboradoresApi
      .listarAtivos(this.busca.trim())
      .pipe(
        finalize(() => this.carregando.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (dados) => this.colaboradores.set(dados),
        error: () => this.erro.set('Não foi possível consultar os colaboradores.'),
      });
  }
  consultar(): void {
    this.perfis.set(null);
    this.erro.set('');
    this.sucesso.set('');
    if (this.selecionado === null) return;
    this.carregando.set(true);
    this.api
      .perfis(this.selecionado)
      .pipe(
        finalize(() => this.carregando.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({ next: (dados) => this.perfis.set(dados), error: (e) => this.mostrarErro(e) });
  }
  alterar(perfil: Perfil, atribuir: boolean): void {
    const dados = this.perfis();
    if (!dados?.podeAlterar || this.salvando()) return;
    this.salvando.set(true);
    this.erro.set('');
    this.sucesso.set('');
    this.api
      .alterarPerfil(dados.colaboradorId, perfil, atribuir)
      .pipe(
        finalize(() => this.salvando.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (resposta) => {
          this.perfis.set(resposta);
          this.sucesso.set(
            'Perfil atualizado. As sessões do colaborador foram encerradas; ele deverá entrar novamente.',
          );
        },
        error: (e) => {
          this.perfis.set(null);
          this.mostrarErro(e);
        },
      });
  }
  private mostrarErro(erro: { status?: number }): void {
    this.erro.set(
      erro.status === 403
        ? 'Sua permissão atual não autoriza alterar esta conta ou este perfil.'
        : 'Não foi possível concluir a operação. Atualize a consulta antes de tentar novamente.',
    );
  }
}
