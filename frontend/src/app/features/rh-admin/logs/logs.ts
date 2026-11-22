import { HttpClient } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ButtonModule } from 'primeng/button';
import { MessageModule } from 'primeng/message';
import { TableModule } from 'primeng/table';
import { finalize } from 'rxjs';

import { mensagemDaApi } from '../../folha/folha-api.models';

// Formato de PaginaEventosAuditoriaResponse / EventoAuditoriaResponse (backend modulo/auditoria/DTO).
export interface EventoAuditoria {
  id: number;
  ocorridoEm: string;
  atorId: string;
  nomeAtor: string | null;
  acao: string;
  entidade: string;
  entidadeId: number;
  detalhe: string | null;
}

export interface PaginaEventosAuditoria {
  itens: EventoAuditoria[];
  pagina: number;
  tamanho: number;
  totalItens: number;
  totalPaginas: number;
}

export const TAMANHO_PAGINA = 20;

const ROTULOS_ACAO: Record<string, string> = {
  ADMISSAO_INICIADA: 'Admissão iniciada',
  ADMISSAO_REINICIADA: 'Admissão reiniciada',
  ADMISSAO_CANCELADA: 'Admissão cancelada',
  ADMISSAO_EFETIVADA: 'Admissão efetivada',
  DADOS_PESSOAIS_ADMISSAO_ATUALIZADOS: 'Dados pessoais da admissão atualizados',
  DEPENDENTES_ADMISSAO_ATUALIZADOS: 'Dependentes da admissão atualizados',
  CONTRATO_ADMISSAO_ATUALIZADO: 'Contrato da admissão atualizado',
  DOCUMENTO_ADMISSAO_ENVIADO: 'Documento de admissão enviado',
  DOCUMENTO_ADMISSAO_BAIXADO: 'Documento de admissão baixado',
  DADOS_PESSOAIS_COLABORADOR_ATUALIZADOS: 'Dados pessoais atualizados',
  CONTRATO_COLABORADOR_ATUALIZADO: 'Alteração contratual',
  DEPENDENTE_COLABORADOR_CRIADO: 'Dependente incluído',
  DEPENDENTE_COLABORADOR_ATUALIZADO: 'Dependente atualizado',
  DEPENDENTE_COLABORADOR_INATIVADO: 'Dependente removido',
  FOTO_COLABORADOR_ATUALIZADA: 'Foto atualizada',
  FOTO_COLABORADOR_REMOVIDA: 'Foto removida',
  ADICIONAR_ENTRADA_CONTRATUAL: 'Valor do contrato incluído',
  ALTERAR_ENTRADA_CONTRATUAL: 'Valor do contrato alterado',
  SUBSTITUIR_ENTRADA_CONTRATUAL: 'Valor do contrato substituído',
  EXCLUIR_ENTRADA_CONTRATUAL: 'Valor do contrato removido',
  ADICIONAR_ASSOCIACAO_CALCULO: 'Cálculo associado ao contrato',
  EXCLUIR_ASSOCIACAO_CALCULO: 'Cálculo removido do contrato',
  ENCERRAR_CONFIGURACAO_FOLHA: 'Configuração da folha encerrada',
  CRIAR_COMPETENCIA: 'Competência aberta',
  EXCLUIR_COMPETENCIA: 'Competência excluída',
  FECHAR_COMPETENCIA: 'Competência fechada',
  REABRIR_COMPETENCIA: 'Competência reaberta',
  PUBLICAR_COMPETENCIA: 'Competência publicada',
  DESPUBLICAR_COMPETENCIA: 'Competência despublicada',
  SELECIONAR_UPLOAD: 'Upload escolhido para a competência',
  REGISTRAR_UPLOAD: 'Upload enviado',
  CALCULAR_UPLOAD: 'Upload calculado',
  FALHA_CALCULO_UPLOAD: 'Falha no cálculo do upload',
  CRIAR_VARIAVEL: 'Variável criada',
  ATUALIZAR_VARIAVEL: 'Variável alterada',
  RENOMEAR_REFERENCIA: 'Referência renomeada',
  ALTERNAR_OBRIGATORIEDADE: 'Obrigatoriedade alterada',
  EXCLUIR_VARIAVEL: 'Variável excluída',
};

const ROTULOS_PERFIL: Record<string, string> = {
  FUNCIONARIO: 'Funcionário',
  GESTOR: 'Gestor',
  FUNCIONARIO_RH: 'Funcionário de RH',
  GESTOR_RH: 'Gestor de RH',
  ADMIN: 'Administrador',
};

const ROTULOS_ENTIDADE: Record<string, string> = {
  COLABORADOR: 'Colaborador',
  CONTRATO_TRABALHO: 'Contrato',
  ContratoTrabalho: 'Contrato',
  DEPENDENTE: 'Dependente',
  DOCUMENTO_ADMISSAO: 'Documento de admissão',
  Competencia: 'Competência',
  StatusCompetenciaFluxoCalculo: 'Competência',
  Upload: 'Upload',
  Variavel: 'Variável',
  EntradaContratual: 'Valor do contrato',
  AssociacaoCalculoContratual: 'Cálculo do contrato',
};

/** Trilha de auditoria (HU045/HU046): só leitura, restrita ao Gestor de RH no backend. */
@Component({
  selector: 'app-logs',
  imports: [ButtonModule, MessageModule, TableModule],
  templateUrl: './logs.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LogsComponent {
  private readonly http = inject(HttpClient);
  private readonly destroyRef = inject(DestroyRef);

  readonly pagina = signal<PaginaEventosAuditoria | null>(null);
  readonly carregando = signal(true);
  readonly mensagemErro = signal('');

  constructor() {
    this.carregar(0);
  }

  carregar(numero: number): void {
    this.carregando.set(true);
    this.http
      .get<PaginaEventosAuditoria>('/api/auditoria/eventos', {
        params: { pagina: numero, tamanho: TAMANHO_PAGINA },
      })
      .pipe(
        finalize(() => this.carregando.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (pagina) => {
          this.mensagemErro.set('');
          this.pagina.set(pagina);
        },
        error: (erro: unknown) =>
          this.mensagemErro.set(
            mensagemDaApi(erro, 'Não foi possível carregar a trilha de auditoria.'),
          ),
      });
  }

  rotuloAcao(acao: string): string {
    const conhecido = ROTULOS_ACAO[acao];
    if (conhecido) {
      return conhecido;
    }
    const perfil = /^(ATRIBUIR|REMOVER)_PERFIL_(.+)$/.exec(acao);
    if (perfil) {
      const nome = ROTULOS_PERFIL[perfil[2]] ?? perfil[2];
      return `${perfil[1] === 'ATRIBUIR' ? 'Perfil atribuído' : 'Perfil removido'}: ${nome}`;
    }
    const texto = acao.toLowerCase().replace(/_/g, ' ');
    return texto.charAt(0).toUpperCase() + texto.slice(1);
  }

  rotuloEntidade(entidade: string): string {
    return ROTULOS_ENTIDADE[entidade] ?? entidade;
  }

  formatarInstante(instante: string): string {
    return new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'medium' }).format(
      new Date(instante),
    );
  }
}
