import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export type Sexo = 'MASCULINO' | 'FEMININO';

export type EstadoCivil = 'SOLTEIRO' | 'CASADO' | 'DIVORCIADO' | 'VIUVO' | 'SEPARADO';

export type GrauParentesco = 'CONJUGE' | 'FILHO_A' | 'ENTEADO_A' | 'PAI_MAE' | 'OUTRO';

export type TipoContrato =
  'CLT_PRAZO_INDETERMINADO' | 'CLT_PRAZO_DETERMINADO' | 'ESTAGIO' | 'JOVEM_APRENDIZ';

export type StatusColaborador = 'ADMISSAO_EM_ANDAMENTO' | 'CANCELADA' | 'ATIVO' | 'DESLIGADO';

export type StatusContrato =
  'EM_ADMISSAO' | 'ATIVO' | 'AFASTADO' | 'FERIAS' | 'ENCERRADO' | 'CANCELADO';

export interface CriarAdmissaoRequest {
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
}

/** O CPF é a chave da admissão e não pode ser corrigido por este endpoint. */
export type AtualizarDadosPessoaisAdmissaoRequest = Omit<CriarAdmissaoRequest, 'cpf'>;

export interface AdmissaoCriadaResponse {
  id: number;
  status: StatusColaborador;
}

export interface AdmissaoCanceladaResponse {
  id: number;
  status: StatusColaborador;
}

export interface DisponibilidadeCpfResponse {
  disponivel: boolean;
}

export interface DependenteAdmissaoRequest {
  nomeCompleto: string;
  cpf: string;
  dataNascimento: string;
  grauParentesco: GrauParentesco;
  incideIrrf: boolean;
  elegivelSalarioFamilia: boolean;
}

export interface DependenteAdmissaoResponse extends DependenteAdmissaoRequest {
  id: number;
}

export interface AtualizarDependentesAdmissaoRequest {
  dependentes: DependenteAdmissaoRequest[];
}

export interface DependentesAdmissaoResponse {
  admissaoId: number;
  status: StatusColaborador;
  dependentes: DependenteAdmissaoResponse[];
}

export interface AtualizarContratoAdmissaoRequest {
  cargoId: number;
  departamentoId: number;
  jornadaTrabalhoId: number;
  tipoContrato: TipoContrato;
  dataAdmissao: string;
  dataTerminoPrevista: string | null;
  remuneracaoAtual: number;
  clausulaAssecuratoria: boolean;
  rubricaIds: number[];
  emailCorporativo: string;
}

export interface RubricaContratoAdmissaoResponse {
  id: number;
  rubricaId: number;
  codigoESocial: string | null;
  descricao: string;
  tipo: 'PROVENTO' | 'DESCONTO' | 'INFORMATIVA';
  tipoValor: 'VALOR_FIXO' | 'PERCENTUAL_SALARIO_BASE' | 'FORMULA_CUSTOMIZADA';
}

export interface ContratoAdmissaoResponse {
  id: number;
  matricula: string | null;
  tipoContrato: TipoContrato;
  dataAdmissao: string;
  dataTerminoPrevista: string | null;
  remuneracaoAtual: number;
  clausulaAssecuratoria: boolean;
  status: StatusContrato;
  cargoId: number;
  departamentoId: number;
  jornadaTrabalhoId: number;
  rubricas: RubricaContratoAdmissaoResponse[];
}

export interface AdmissaoDetalheResponse extends CriarAdmissaoRequest {
  id: number;
  status: StatusColaborador;
  emailCorporativo: string | null;
  dependentes: DependenteAdmissaoResponse[];
  contrato: ContratoAdmissaoResponse | null;
}

export interface AdmissaoEfetivadaResponse {
  id: number;
  status: StatusColaborador;
  contratoId: number;
  matricula: string;
  senhaInicialTemporaria: string | null;
}

export type TipoDocumentoAdmissao =
  | 'DOCUMENTO_IDENTIFICACAO'
  | 'CPF'
  | 'COMPROVANTE_RESIDENCIA'
  | 'CTPS'
  | 'PIS_PASEP'
  | 'TITULO_ELEITOR'
  | 'CERTIFICADO_RESERVISTA'
  | 'CERTIDAO_CIVIL'
  | 'COMPROVANTE_ESCOLARIDADE'
  | 'DADOS_BANCARIOS'
  | 'EXAME_ADMISSIONAL'
  | 'OUTRO';

export interface DocumentoAdmissaoResponse {
  id: number;
  tipo: TipoDocumentoAdmissao;
  nomeOriginal: string;
  tipoConteudo: 'application/pdf' | 'image/jpeg' | 'image/png';
  tamanhoBytes: number;
  enviadoEm: string;
  enviadoPor: string;
}

export interface CargoAdmissao {
  id: number;
  titulo: string;
  cbo: string | null;
  pisoSalarial: number;
  tetoSalarial: number;
  ativo: boolean;
}

export interface DepartamentoAdmissao {
  id: number;
  nomeDepartamento: string;
  centroCusto: string;
  estabelecimentoId: number;
  departamentoPaiId: number | null;
  gestorResponsavelId: number | null;
}

export interface JornadaTrabalhoAdmissao {
  id: number;
  descricao: string;
  horasSemanais: number;
  horasMensais: number;
  ativo: boolean;
}

export interface RubricaAdmissao {
  id: number;
  codigoESocial: string | null;
  descricao: string;
  tipo: 'PROVENTO' | 'DESCONTO' | 'INFORMATIVA';
  tipoValor: 'VALOR_FIXO' | 'PERCENTUAL_SALARIO_BASE' | 'FORMULA_CUSTOMIZADA';
  ativo: boolean;
}

@Injectable({ providedIn: 'root' })
export class AdmissaoApiService {
  private readonly http = inject(HttpClient);

  verificarDisponibilidadeCpf(cpf: string): Observable<DisponibilidadeCpfResponse> {
    return this.http.get<DisponibilidadeCpfResponse>('/api/admissoes/disponibilidade-cpf', {
      params: { cpf },
    });
  }

  criar(dados: CriarAdmissaoRequest): Observable<AdmissaoCriadaResponse> {
    return this.http.post<AdmissaoCriadaResponse>('/api/admissoes', dados);
  }

  buscar(id: number): Observable<AdmissaoDetalheResponse> {
    return this.http.get<AdmissaoDetalheResponse>(`/api/admissoes/${id}`);
  }

  cancelar(id: number): Observable<AdmissaoCanceladaResponse> {
    return this.http.post<AdmissaoCanceladaResponse>(`/api/admissoes/${id}/cancelamento`, {});
  }

  atualizarDadosPessoais(
    id: number,
    dados: AtualizarDadosPessoaisAdmissaoRequest,
  ): Observable<AdmissaoDetalheResponse> {
    return this.http.put<AdmissaoDetalheResponse>(`/api/admissoes/${id}/dados-pessoais`, dados);
  }

  atualizarDependentes(
    id: number,
    dados: AtualizarDependentesAdmissaoRequest,
  ): Observable<DependentesAdmissaoResponse> {
    return this.http.put<DependentesAdmissaoResponse>(`/api/admissoes/${id}/dependentes`, dados);
  }

  atualizarContrato(
    id: number,
    dados: AtualizarContratoAdmissaoRequest,
  ): Observable<ContratoAdmissaoResponse> {
    return this.http.put<ContratoAdmissaoResponse>(`/api/admissoes/${id}/contrato`, dados);
  }

  efetivar(id: number): Observable<AdmissaoEfetivadaResponse> {
    return this.http.post<AdmissaoEfetivadaResponse>(`/api/admissoes/${id}/efetivacao`, {});
  }

  listarDocumentos(id: number): Observable<DocumentoAdmissaoResponse[]> {
    return this.http.get<DocumentoAdmissaoResponse[]>(`/api/admissoes/${id}/documentos`);
  }

  enviarDocumento(
    id: number,
    tipo: TipoDocumentoAdmissao,
    arquivo: File,
  ): Observable<DocumentoAdmissaoResponse> {
    const dados = new FormData();
    dados.append('tipo', tipo);
    dados.append('arquivo', arquivo, arquivo.name);
    return this.http.post<DocumentoAdmissaoResponse>(`/api/admissoes/${id}/documentos`, dados);
  }

  baixarDocumento(id: number, documentoId: number): Observable<Blob> {
    return this.http.get(`/api/admissoes/${id}/documentos/${documentoId}/download`, {
      responseType: 'blob',
    });
  }

  listarCargos(): Observable<CargoAdmissao[]> {
    return this.http.get<CargoAdmissao[]>('/api/cargos');
  }

  listarDepartamentos(): Observable<DepartamentoAdmissao[]> {
    return this.http.get<DepartamentoAdmissao[]>('/api/departamentos');
  }

  listarJornadasTrabalho(): Observable<JornadaTrabalhoAdmissao[]> {
    return this.http.get<JornadaTrabalhoAdmissao[]>('/api/jornadas-trabalho');
  }

  listarRubricas(): Observable<RubricaAdmissao[]> {
    return this.http.get<RubricaAdmissao[]>('/api/rubricas');
  }
}
