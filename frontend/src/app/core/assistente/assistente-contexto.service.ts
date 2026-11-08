import { Injectable, inject, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { ContextoAssistente } from './assistente.models';
import type {
  FluxoMotor,
  RubricaFolha,
} from '../../features/rh/folha-pagamento/motor-folha.models';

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
    return {
      origem: 'SERVIDOR',
      contratoId: null,
      variavelAlvo: null,
      variaveis: [],
      rubricas: [],
    };
  }
}

/** Projeção explícita: nomes de pessoas, matrícula, CPF e documentos não fazem parte do DTO. */
export function contextoMotor(
  fluxo: FluxoMotor | null,
  rubricas: RubricaFolha[],
  valores: Record<string, number | null | undefined> = {},
  variavelAlvo: string | null = null,
): ContextoAssistente {
  return {
    origem: 'DEMONSTRACAO',
    contratoId: null,
    variavelAlvo,
    variaveis: (fluxo?.variaveis ?? [])
      .filter((v) => v.habilitada)
      .map((v) => ({
        id: v.id,
        tipo: v.tipo,
        expressao: v.expressao,
        valor: valores[v.id] ?? null,
      })),
    rubricas: rubricas
      .filter((r) => r.habilitada)
      .map((r) => ({
        id: r.id,
        descricao: r.descricao,
        tipo: r.tipo,
        tipoValor: r.tipoValor,
        expressao: r.formula,
        valor: r.valor,
      })),
  };
}
