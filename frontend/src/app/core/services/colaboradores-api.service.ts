import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { EstadoCivil, GrauParentesco, Sexo, TipoContrato } from './admissao-api.service';

export type MotivoAlteracaoContratual =
  'PROMOCAO' | 'TRANSFERENCIA_UNIDADE' | 'REAJUSTE_CONVENCAO' | 'REAJUSTE_MERITO';

export interface ColaboradorAtivoResumoResponse {
  fotoVersao?: string | null;
  id: number;
  nomeCompleto: string;
  cpfMascarado: string;
  emailPessoal: string;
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
  fotoVersao?: string | null;
  id: number;
  nomeCompleto: string;
  cpf: string;
  dataNascimento: string;
  sexo: Sexo;
  estadoCivil: EstadoCivil;
  rg: string | null;
  emailPessoal: string | null;
  telefone: string | null;
  cep: string;
  logradouro: string;
  numero: string;
  complemento: string | null;
  bairro: string;
  cidade: string;
  uf: string;
  contrato: ContratoAtivoResponse;
}

export interface AtualizarDadosPessoaisColaboradorRequest {
  nomeCompleto: string;
  sexo: Sexo;
  estadoCivil: EstadoCivil;
  rg: string | null;
  emailPessoal: string;
  telefone: string | null;
  cep: string;
  logradouro: string;
  numero: string;
  complemento: string | null;
  bairro: string;
  cidade: string;
  uf: string;
}

export interface DependenteColaboradorRequest {
  nomeCompleto: string;
  cpf: string;
  dataNascimento: string;
  grauParentesco: GrauParentesco;
  incideIrrf: boolean;
  elegivelSalarioFamilia: boolean;
}

export interface DependenteColaboradorResponse extends DependenteColaboradorRequest {
  id: number;
  idade: number;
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

  enviarFoto(id: number, arquivo: File, versao: string | null | undefined) {
    const dados = new FormData();
    dados.append('arquivo', arquivo);
    return this.http.put<{ versao: string }>(`/api/colaboradores/${id}/foto`, dados, {
      headers: { 'If-Match': `"${versao ?? '0'}"` },
    });
  }

  removerFoto(id: number, versao: string) {
    return this.http.delete<void>(`/api/colaboradores/${id}/foto`, {
      headers: { 'If-Match': `"${versao}"` },
    });
  }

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

  listarDependentes(id: number): Observable<DependenteColaboradorResponse[]> {
    return this.http.get<DependenteColaboradorResponse[]>(`/api/colaboradores/${id}/dependentes`);
  }

  criarDependente(
    id: number,
    dados: DependenteColaboradorRequest,
  ): Observable<DependenteColaboradorResponse> {
    return this.http.post<DependenteColaboradorResponse>(
      `/api/colaboradores/${id}/dependentes`,
      dados,
    );
  }

  atualizarDependente(
    id: number,
    dependenteId: number,
    dados: DependenteColaboradorRequest,
  ): Observable<DependenteColaboradorResponse> {
    return this.http.put<DependenteColaboradorResponse>(
      `/api/colaboradores/${id}/dependentes/${dependenteId}`,
      dados,
    );
  }

  inativarDependente(id: number, dependenteId: number): Observable<void> {
    return this.http.delete<void>(`/api/colaboradores/${id}/dependentes/${dependenteId}`);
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
