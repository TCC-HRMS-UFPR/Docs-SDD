import { Injectable, inject, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { ContextoAssistente } from './assistente.models';

@Injectable({ providedIn: 'root' })
export class AssistenteContextoService {
  private readonly keycloak = inject(Keycloak, { optional: true });
  private contaDoContexto: string | undefined;
  private readonly contasDosDonos = new WeakMap<object, string | undefined>();
  readonly aberto = signal(false);
  readonly selecao = signal('geral');
  private ler: () => ContextoAssistente = () => this.geral();
  private dono: object | null = null;
  registrar(dono: object, selecao: string, ler: () => ContextoAssistente): void {
    // Uma instância de tela antiga não pode promover seu rascunho à nova conta.
    if (!this.contasDosDonos.has(dono)) this.contasDosDonos.set(dono, this.keycloak?.subject);
    this.contaDoContexto = this.contasDosDonos.get(dono);
    this.dono = dono;
    this.ler = ler;
    this.selecao.set(selecao);
  }
  liberar(dono: object): void {
    if (this.dono !== dono) return;
    this.dono = null;
    this.ler = () => this.geral();
    this.selecao.set('geral');
  }
  atual(): ContextoAssistente {
    return structuredClone(
      this.contaDoContexto === this.keycloak?.subject ? this.ler() : this.geral(),
    );
  }
  private geral(): ContextoAssistente {
    return { contratoId: null, variavelAlvo: null };
  }
}
