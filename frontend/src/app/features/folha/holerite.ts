import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

import { FolhaPagamentoResponse, formatarMoeda } from './folha-api.models';
import { rotuloVariavel } from './rotulo-variavel';

/** Dados institucionais do cabeçalho; sem CPF nem endereço. */
export interface CabecalhoHolerite {
  competencia: string;
  nome: string | null;
  matricula: string;
  cargo?: string | null;
  departamento?: string | null;
  estabelecimento?: string | null;
  empresa?: string | null;
}

interface LinhaHolerite {
  descricao: string;
  provento: number | null;
  desconto: number | null;
}

/** Holerite de um contrato, pronto para "Salvar como PDF" no navegador. */
@Component({
  selector: 'app-holerite',
  templateUrl: './holerite.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class HoleriteComponent {
  readonly folha = input.required<FolhaPagamentoResponse>();
  readonly cabecalho = input.required<CabecalhoHolerite>();
  /** Ex.: "Prévia: competência ainda não publicada" na visão do RH. */
  readonly aviso = input<string | null>(null);

  readonly linhas = computed<LinhaHolerite[]>(() => [
    ...this.folha()
      .proventos.filter(temValor)
      .map((v) => ({
        descricao: rotuloVariavel(v.variavel),
        provento: v.valor,
        desconto: null,
      })),
    ...this.folha()
      .descontos.filter(temValor)
      .map((v) => ({
        descricao: rotuloVariavel(v.variavel),
        provento: null,
        desconto: v.valor,
      })),
  ]);

  readonly informativos = computed(() => this.folha().informativos.filter(temValor));

  readonly formatarMoeda = formatarMoeda;
  readonly rotuloVariavel = rotuloVariavel;
}

// Rubricas zeradas (ex.: insalubridade de quem não a recebe) não aparecem no holerite.
function temValor(item: { valor: number }): boolean {
  return item.valor !== 0;
}
