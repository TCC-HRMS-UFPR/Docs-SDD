import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { EstadoCivil, Sexo, TipoContrato } from './admissao-api.service';

export type MotivoAlteracaoContratual =
  'PROMOCAO' | 'TRANSFERENCIA_UNIDADE' | 'REAJUSTE_CONVENCAO' | 'REAJUSTE_MERITO';

export interface ColaboradorAtivoResumoResponse {
  id: number;
  nomeCompleto: string;
  cpfMascarado: string;
  emailCorporativo: string;
  matricula: string;
  cargo: string;
  departamento: string;
}

export interface RubricaContratoAtivoResponse {
  rubricaId: number;
  descricao: string;
}

export interface ContratoAtivoResponse {
  id: number;
  matricula: string;
  tipoContrato: TipoContrato;
  dataAdmissao: string;
  dataTerminoPrevista: string | null;
  remuneracaoAtual: number;
  clausulaAssecuratoria: boolean;
  cargoId: number;
  cargo: string;
  departamentoId: number;
  departamento: string;
  jornadaTrabalhoId: number;
  jornadaTrabalho: string;
  rubricas: RubricaContratoAtivoResponse[];
}

export interface ColaboradorAtivoDetalheResponse {
  id: number;
  nomeCompleto: string;
  cpf: string;
  dataNascimento: string;
  sexo: Sexo;
  estadoCivil: EstadoCivil;
  cep: string;
  logradouro: string;
  numero: string;
  complemento: string | null;
  bairro: string;
  cidade: string;
  uf: string;
  emailCorporativo: string;
  contrato: ContratoAtivoResponse;
}

export interface AtualizarDadosPessoaisColaboradorRequest {
  nomeCompleto: string;
  sexo: Sexo;
  estadoCivil: EstadoCivil;
  cep: string;
  logradouro: string;
  numero: string;
  complemento: string | null;
  bairro: string;
  cidade: string;
  uf: string;
}

export interface AtualizarContratoColaboradorRequest {
  cargoId: number;
  departamentoId: number;
  jornadaTrabalhoId: number;
  tipoContrato: TipoContrato;
  dataTerminoPrevista: string | null;
  remuneracaoAtual: number;
  clausulaAssecuratoria: boolean;
  rubricaIds: number[];
  dataVigencia: string;
  motivo: MotivoAlteracaoContratual;
}

export interface HistoricoCadastralColaboradorResponse {
  id: number;
  alteradoEm: string;
  alteradoPor: string;
  dadosAnteriores: string;
  dadosNovos: string;
}

export interface HistoricoContratualResponse {
  id: number;
  dataInicio: string;
  dataFim: string | null;
  motivo: 'ADMISSAO' | MotivoAlteracaoContratual;
  tipoContrato: TipoContrato;
  dataTerminoPrevista: string | null;
  remuneracaoAtual: number;
  clausulaAssecuratoria: boolean;
  cargoId: number;
  cargo: string;
  departamentoId: number;
  departamento: string;
  jornadaTrabalhoId: number;
  jornadaTrabalho: string;
  rubricas: RubricaContratoAtivoResponse[];
}

@Injectable({ providedIn: 'root' })
export class ColaboradoresApiService {
  private readonly http = inject(HttpClient);

  listarAtivos(busca = ''): Observable<ColaboradorAtivoResumoResponse[]> {
    return this.http.get<ColaboradorAtivoResumoResponse[]>('/api/colaboradores', {
      params: { busca },
    });
  }

  buscarAtivo(id: number): Observable<ColaboradorAtivoDetalheResponse> {
    return this.http.get<ColaboradorAtivoDetalheResponse>(`/api/colaboradores/${id}`);
  }

  atualizarDadosPessoais(
    id: number,
    dados: AtualizarDadosPessoaisColaboradorRequest,
  ): Observable<ColaboradorAtivoDetalheResponse> {
    return this.http.put<ColaboradorAtivoDetalheResponse>(
      `/api/colaboradores/${id}/dados-pessoais`,
      dados,
    );
  }

  atualizarContrato(
    id: number,
    dados: AtualizarContratoColaboradorRequest,
  ): Observable<ColaboradorAtivoDetalheResponse> {
    return this.http.put<ColaboradorAtivoDetalheResponse>(
      `/api/colaboradores/${id}/contrato`,
      dados,
    );
  }

  historicoCadastral(id: number): Observable<HistoricoCadastralColaboradorResponse[]> {
    return this.http.get<HistoricoCadastralColaboradorResponse[]>(
      `/api/colaboradores/${id}/historico/cadastral`,
    );
  }

  historicoContratual(id: number): Observable<HistoricoContratualResponse[]> {
    return this.http.get<HistoricoContratualResponse[]>(
      `/api/colaboradores/${id}/historico/contratual`,
    );
  }
}
