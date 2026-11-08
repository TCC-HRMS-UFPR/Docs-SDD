import { DestroyRef, Injectable, effect, inject, signal } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import Keycloak from 'keycloak-js';
import { KEYCLOAK_EVENT_SIGNAL } from 'keycloak-angular';
import { Subscription } from 'rxjs';
import { AssistenteContextoService } from './assistente-contexto.service';
import { RespostaAssistente, TurnoAssistente } from './assistente.models';
import { analisarExpressao, validarExpressoes } from './expressao-aritmetica';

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
    try {
      validarExpressoes(contexto.variaveis);
    } catch (e) {
      this.erro.set(e instanceof Error ? e.message : 'Verifique as expressões do catálogo.');
      return false;
    }
    const corpo = {
      mensagem: mensagem.trim(),
      contexto,
      historico: this.historico()
        .slice(-12)
        .map(({ papel, conteudo }) => ({ papel, conteudo })),
    };
    if (new TextEncoder().encode(JSON.stringify(corpo)).length > 65536) {
      this.erro.set(
        'Mensagem, histórico e catálogo excedem 64 KiB. Limpe a conversa ou reduza a seleção.',
      );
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
          // Consome apenas o DTO; não extrai fórmulas da mensagem em texto livre.
          try {
            if (resposta.tipo === 'EXPRESSAO') {
              const deps = analisarExpressao(
                resposta.expressao ?? '',
                new Set(contexto.variaveis.map((v) => v.id)),
              ).dependencias;
              if (
                JSON.stringify([...deps].sort()) !== JSON.stringify([...resposta.variaveis].sort())
              )
                throw new Error();
            }
            this.historico.update((h) =>
              [...h, { papel: 'assistant' as const, conteudo: resposta.mensagem, resposta }].slice(
                -24,
              ),
            );
          } catch {
            this.erro.set('Resposta inválida do assistente. Tente novamente.');
          }
          this.carregando.set(false);
        },
        error: (error: HttpErrorResponse) => {
          this.conferirSessao();
          if (revisao !== this.revisao()) return;
          const mensagens: Record<number, string> = {
            400: 'Revise o catálogo e remova dados pessoais da mensagem.',
            401: 'Autentique-se novamente.',
            403: 'Assistente disponível apenas para RH.',
            404: 'O contrato selecionado não está disponível ou não está ativo.',
            413: 'Mensagem e contexto excedem o limite.',
            429: 'Limite de consultas atingido. Aguarde um minuto.',
            502: 'A rota não entregou uma resposta estruturada válida. Tente novamente mais tarde.',
            503: 'Assistente desabilitado ou indisponível neste ambiente.',
            504: 'Tempo de resposta excedido. Tente novamente.',
          };
          this.erro.set(
            mensagens[error.status] ??
              'Não foi possível consultar o assistente. Verifique sua conexão.',
          );
          this.carregando.set(false);
        },
      });
    return true;
  }
}
