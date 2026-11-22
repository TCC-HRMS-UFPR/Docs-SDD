import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { take } from 'rxjs';
import { ButtonModule } from 'primeng/button';
import { MessageModule } from 'primeng/message';
import { ProgressSpinnerModule } from 'primeng/progressspinner';
import { SelectModule } from 'primeng/select';

import {
  AdmissaoApiService,
  DocumentoAdmissaoResponse,
  TipoDocumentoAdmissao,
} from '../../core/services/admissao-api.service';
import { SidebarComponent } from '../../layout/sidebar/sidebar';

interface OpcaoDocumento {
  label: string;
  value: TipoDocumentoAdmissao;
}

@Component({
  selector: 'app-admissao-documentos',
  imports: [
    FormsModule,
    ButtonModule,
    MessageModule,
    ProgressSpinnerModule,
    SelectModule,
    SidebarComponent,
  ],
  templateUrl: './admissao-documentos.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdmissaoDocumentosComponent {
  private readonly admissaoApi = inject(AdmissaoApiService);
  private readonly router = inject(Router);

  readonly admissaoId = inject(ActivatedRoute).snapshot.paramMap.get('id');
  readonly documentosOptions: OpcaoDocumento[] = [
    { label: 'Documento de identificação', value: 'DOCUMENTO_IDENTIFICACAO' },
    { label: 'CPF', value: 'CPF' },
    { label: 'Comprovante de residência', value: 'COMPROVANTE_RESIDENCIA' },
    { label: 'Carteira de trabalho (CTPS)', value: 'CTPS' },
    { label: 'PIS/PASEP', value: 'PIS_PASEP' },
    { label: 'Título de eleitor', value: 'TITULO_ELEITOR' },
    { label: 'Certificado de reservista', value: 'CERTIFICADO_RESERVISTA' },
    { label: 'Certidão civil', value: 'CERTIDAO_CIVIL' },
    { label: 'Comprovante de escolaridade', value: 'COMPROVANTE_ESCOLARIDADE' },
    { label: 'Dados bancários', value: 'DADOS_BANCARIOS' },
    { label: 'Exame admissional', value: 'EXAME_ADMISSIONAL' },
    { label: 'Outro documento', value: 'OUTRO' },
  ];

  readonly carregando = signal(true);
  readonly enviando = signal(false);
  readonly baixandoId = signal<number | null>(null);
  private readonly campoArquivo = viewChild<ElementRef<HTMLInputElement>>('campoArquivo');
  readonly erro = signal('');
  readonly documentos = signal<DocumentoAdmissaoResponse[]>([]);
  readonly tipoSelecionado = signal<TipoDocumentoAdmissao | null>(null);
  readonly arquivoSelecionado = signal<File | null>(null);
  readonly podeEnviar = signal(false);

  constructor() {
    this.carregar();
  }

  selecionarArquivo(event: Event): void {
    const input = event.target as HTMLInputElement;
    const arquivo = input.files?.item(0) ?? null;
    this.erro.set('');
    if (!arquivo) {
      this.arquivoSelecionado.set(null);
      return;
    }
    if (arquivo.size > 10 * 1024 * 1024) {
      this.arquivoSelecionado.set(null);
      input.value = '';
      this.erro.set('O arquivo deve ter no máximo 10 MB.');
      return;
    }
    if (!['application/pdf', 'image/jpeg', 'image/png'].includes(arquivo.type)) {
      this.arquivoSelecionado.set(null);
      input.value = '';
      this.erro.set('Envie um arquivo PDF, JPEG ou PNG.');
      return;
    }
    this.arquivoSelecionado.set(arquivo);
  }

  enviar(): void {
    const admissaoId = this.idNumerico();
    const tipo = this.tipoSelecionado();
    const arquivo = this.arquivoSelecionado();
    if (admissaoId === null || !this.podeEnviar() || !tipo || !arquivo || this.enviando()) {
      if (!this.podeEnviar()) {
        this.erro.set('Esta admissão está em modo somente leitura para documentos.');
        return;
      }
      if (!tipo || !arquivo) {
        this.erro.set('Selecione o tipo e o arquivo antes de enviar.');
      }
      return;
    }

    this.erro.set('');
    this.enviando.set(true);
    this.admissaoApi
      .enviarDocumento(admissaoId, tipo, arquivo)
      .pipe(take(1))
      .subscribe({
        next: (documento) => {
          this.enviando.set(false);
          this.documentos.update((atuais) => [documento, ...atuais]);
          this.tipoSelecionado.set(null);
          this.arquivoSelecionado.set(null);
          const campo = this.campoArquivo()?.nativeElement;
          if (campo) campo.value = '';
        },
        error: (error: { status?: number; error?: { detail?: string } }) => {
          this.enviando.set(false);
          this.erro.set(this.mensagemDeErro(error, 'Não foi possível enviar o documento.'));
        },
      });
  }

  baixar(documento: DocumentoAdmissaoResponse): void {
    const admissaoId = this.idNumerico();
    if (admissaoId === null || this.baixandoId() !== null) {
      return;
    }
    this.erro.set('');
    this.baixandoId.set(documento.id);
    this.admissaoApi
      .baixarDocumento(admissaoId, documento.id)
      .pipe(take(1))
      .subscribe({
        next: (conteudo) => {
          this.baixandoId.set(null);
          const url = URL.createObjectURL(conteudo);
          const link = document.createElement('a');
          link.href = url;
          link.download = documento.nomeOriginal;
          link.click();
          URL.revokeObjectURL(url);
        },
        error: (error: { status?: number; error?: { detail?: string } }) => {
          this.baixandoId.set(null);
          this.erro.set(this.mensagemDeErro(error, 'Não foi possível baixar o documento.'));
        },
      });
  }

  voltarParaDependentes(): void {
    const admissaoId = this.idNumerico();
    if (admissaoId !== null && !this.enviando()) {
      this.router.navigate(['/rh/admissoes', admissaoId, 'dependentes']);
    }
  }

  avancarParaContrato(): void {
    const admissaoId = this.idNumerico();
    if (admissaoId !== null && !this.enviando()) {
      this.router.navigate(['/rh/admissoes', admissaoId, 'contrato']);
    }
  }

  voltarParaColaboradores(): void {
    if (!this.enviando()) {
      this.router.navigate(['/funcionario']);
    }
  }

  labelDoTipo(tipo: TipoDocumentoAdmissao): string {
    return this.documentosOptions.find((opcao) => opcao.value === tipo)?.label ?? tipo;
  }

  formatarTamanho(tamanho: number): string {
    const formato = { maximumFractionDigits: 1 };
    if (tamanho < 1024) return `${tamanho} B`;
    if (tamanho < 1024 * 1024) return `${(tamanho / 1024).toLocaleString('pt-BR', formato)} KB`;
    return `${(tamanho / (1024 * 1024)).toLocaleString('pt-BR', formato)} MB`;
  }

  formatarData(data: string): string {
    return new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' }).format(
      new Date(data),
    );
  }

  private carregar(): void {
    const admissaoId = this.idNumerico();
    if (admissaoId === null) {
      this.carregando.set(false);
      this.erro.set('Identificador de admissão inválido.');
      return;
    }
    this.admissaoApi
      .buscar(admissaoId)
      .pipe(take(1))
      .subscribe({
        next: (admissao) => {
          this.podeEnviar.set(admissao.status === 'ADMISSAO_EM_ANDAMENTO');
          this.admissaoApi
            .listarDocumentos(admissaoId)
            .pipe(take(1))
            .subscribe({
              next: (documentos) => {
                this.carregando.set(false);
                this.documentos.set(documentos);
              },
              error: (error: { status?: number; error?: { detail?: string } }) => {
                this.carregando.set(false);
                this.erro.set(
                  this.mensagemDeErro(error, 'Não foi possível carregar os documentos.'),
                );
              },
            });
        },
        error: (error: { status?: number; error?: { detail?: string } }) => {
          this.carregando.set(false);
          this.erro.set(this.mensagemDeErro(error, 'Não foi possível carregar a admissão.'));
        },
      });
  }

  private idNumerico(): number | null {
    const value = Number(this.admissaoId);
    return Number.isSafeInteger(value) && value > 0 ? value : null;
  }

  private mensagemDeErro(
    error: { status?: number; error?: { detail?: string } },
    fallback: string,
  ): string {
    if (error.status === 401 || error.status === 403) {
      return 'Sua sessão não tem permissão para consultar documentos desta admissão.';
    }
    if (error.status === 503) {
      return 'O armazenamento de documentos ainda não está configurado. Você pode avançar sem anexos.';
    }
    return error.error?.detail ?? fallback;
  }
}
