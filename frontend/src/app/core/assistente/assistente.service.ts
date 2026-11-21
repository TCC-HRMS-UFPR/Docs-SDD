import { DestroyRef, Injectable, effect, inject, signal } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import Keycloak from 'keycloak-js';
import { KEYCLOAK_EVENT_SIGNAL } from 'keycloak-angular';
import { Subscription } from 'rxjs';
import { AssistenteContextoService } from './assistente-contexto.service';
import { RespostaAssistente, TurnoAssistente } from './assistente.models';

@Injectable({ providedIn: 'root' })
export class AssistenteService {
  private readonly http = inject(HttpClient);
  private readonly keycloak = inject(Keycloak);
  private readonly eventos = inject(KEYCLOAK_EVENT_SIGNAL, { optional: true });
  readonly contexto = inject(AssistenteContextoService);
  readonly historico = signal<TurnoAssistente[]>([]);
  readonly carregando = signal(false);
  readonly erro = signal('');
  readonly revisao = signal(0);
  private requisicao?: Subscription;
  private identidade = '';
  constructor() {
    effect(() => {
      this.eventos?.();
      this.conferirSessao();
    });
    inject(DestroyRef).onDestroy(() => this.requisicao?.unsubscribe());
  }
  conferirSessao(): void {
    const roles = this.keycloak.resourceAccess?.['spring-backend']?.roles ?? [];
    const rh = roles.some((r) => ['FUNCIONARIO_RH', 'GESTOR_RH'].includes(r));
    const chave = `${this.keycloak.authenticated === false ? '' : (this.keycloak.subject ?? '')}:${rh}:${this.contexto.selecao()}`;
    if (chave !== this.identidade) {
      this.identidade = chave;
      this.limpar();
    }
  }
  limpar(): void {
    this.requisicao?.unsubscribe();
    this.revisao.update((r) => r + 1);
    this.historico.set([]);
    this.erro.set('');
    this.carregando.set(false);
  }
  enviar(mensagem: string): boolean {
    this.conferirSessao();
    if (this.carregando() || !mensagem.trim()) return false;
    if (!this.keycloak.subject || this.keycloak.authenticated === false) {
      this.erro.set('Autentique-se novamente.');
      return false;
    }
    if (mensagem.length > 4000) {
      this.erro.set('Mensagem limitada a 4000 caracteres.');
      return false;
    }
    const contexto = this.contexto.atual();
    const corpo = {
      mensagem: mensagem.trim(),
      contexto,
      historico: this.historico()
        .slice(-12)
        .map(({ papel, conteudo }) => ({ papel, conteudo })),
    };
    if (new TextEncoder().encode(JSON.stringify(corpo)).length > 65536) {
      this.erro.set('Mensagem e histórico excedem 64 KiB. Limpe a conversa.');
      return false;
    }
    this.erro.set('');
    this.carregando.set(true);
    this.historico.update((h) =>
      [...h, { papel: 'user' as const, conteudo: mensagem.trim() }].slice(-24),
    );
    const revisao = this.revisao();
    this.requisicao = this.http
      .post<RespostaAssistente>('/api/assistente/mensagens', corpo)
      .subscribe({
        next: (resposta) => {
          this.conferirSessao();
          if (revisao !== this.revisao()) return;
          // A expressão já foi conferida pelo motor no servidor; nada é extraído do texto livre.
          this.historico.update((h) =>
            [...h, { papel: 'assistant' as const, conteudo: resposta.mensagem, resposta }].slice(
              -24,
            ),
          );
          this.carregando.set(false);
        },
        error: (error: HttpErrorResponse) => {
          this.conferirSessao();
          if (revisao !== this.revisao()) return;
          const mensagens: Record<number, string> = {
            400: 'Remova dados pessoais da mensagem e tente de novo.',
            401: 'Autentique-se novamente.',
            403: 'Assistente disponível apenas para RH.',
            404: 'O contrato selecionado não está disponível ou não está ativo.',
            413: 'Mensagem e contexto excedem o limite.',
            502: 'A rota não entregou uma resposta estruturada válida. Tente novamente mais tarde.',
            503: 'Assistente desabilitado ou indisponível neste ambiente.',
            504: 'Tempo de resposta excedido. Tente novamente.',
          };
          // No 429 o backend diz se é a consulta anterior em andamento ou o limite por minuto.
          const detalhe = error.status === 429 ? textoDoProblema(error) : null;
          this.erro.set(
            detalhe ??
              mensagens[error.status] ??
              'Não foi possível consultar o assistente. Verifique sua conexão.',
          );
          this.carregando.set(false);
        },
      });
    return true;
  }
}

function textoDoProblema(error: HttpErrorResponse): string {
  const detalhe = (error.error as { detail?: unknown } | null)?.detail;
  return typeof detalhe === 'string' && detalhe.length <= 300
    ? detalhe
    : 'Limite de consultas atingido. Aguarde um minuto.';
}
