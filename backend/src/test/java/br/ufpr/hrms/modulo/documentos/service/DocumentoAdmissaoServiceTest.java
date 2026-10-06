package br.ufpr.hrms.modulo.documentos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.ufpr.hrms.modulo.auditoria.service.AuditoriaService;
import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.model.EstadoCivil;
import br.ufpr.hrms.modulo.colaboradores.model.Sexo;
import br.ufpr.hrms.modulo.colaboradores.repository.ColaboradorRepository;
import br.ufpr.hrms.modulo.documentos.exception.DocumentoAdmissaoInvalidoException;
import br.ufpr.hrms.modulo.documentos.model.DocumentoAdmissao;
import br.ufpr.hrms.modulo.documentos.model.TipoDocumentoAdmissao;
import br.ufpr.hrms.modulo.documentos.repository.DocumentoAdmissaoRepository;
import br.ufpr.hrms.modulo.documentos.storage.ArmazenamentoDocumento;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionSynchronization;

@ExtendWith(MockitoExtension.class)
class DocumentoAdmissaoServiceTest {

    @Mock
    private ColaboradorRepository colaboradorRepository;

    @Mock
    private DocumentoAdmissaoRepository documentoAdmissaoRepository;

    @Mock
    private ArmazenamentoDocumento armazenamentoDocumento;

    @Mock
    private CompensacaoDocumentoService compensacaoDocumentoService;

    @Mock
    private AuditoriaService auditoriaService;

    @InjectMocks
    private DocumentoAdmissaoService documentoAdmissaoService;

    @BeforeEach
    void iniciarSincronizacaoTransacional() {
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void limparSincronizacaoTransacional() {
        TransactionSynchronizationManager.clearSynchronization();
    }

    @Test
    void storesOnlyPrivateMetadataAfterValidatingTheBinarySignature() {
        Colaborador colaborador = colaboradorEmAndamento(7L);
        MockMultipartFile arquivo = new MockMultipartFile(
                "arquivo",
                "identidade.pdf",
                "application/pdf",
                "%PDF-1.7\nconteudo".getBytes(java.nio.charset.StandardCharsets.US_ASCII)
        );
        when(colaboradorRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(colaborador));
        when(auditoriaService.identificadorAtorAtual()).thenReturn("rh.operacional");
        when(documentoAdmissaoRepository.save(any(DocumentoAdmissao.class))).thenAnswer(invocation -> {
            DocumentoAdmissao documento = invocation.getArgument(0);
            ReflectionTestUtils.setField(documento, "id", 19L);
            return documento;
        });

        var response = documentoAdmissaoService.enviar(7L, TipoDocumentoAdmissao.DOCUMENTO_IDENTIFICACAO, arquivo);

        assertThat(response.id()).isEqualTo(19L);
        assertThat(response.tipoConteudo()).isEqualTo("application/pdf");
        assertThat(response.nomeOriginal()).isEqualTo("identidade.pdf");
        verify(armazenamentoDocumento).armazenar(any(String.class), eq("application/pdf"), eq(arquivo.getSize()), any(InputStream.class));
        ArgumentCaptor<DocumentoAdmissao> captor = ArgumentCaptor.forClass(DocumentoAdmissao.class);
        verify(documentoAdmissaoRepository).save(captor.capture());
        assertThat(captor.getValue().getChaveArmazenamento()).startsWith("admissoes/7/documento_identificacao/");
        assertThat(captor.getValue().getChecksumSha256()).hasSize(64);
        verify(auditoriaService).registrar("DOCUMENTO_ADMISSAO_ENVIADO", "DOCUMENTO_ADMISSAO", 19L);
    }

    @Test
    void rejectsDisguisedOrUnsupportedFilesBeforeCallingStorage() {
        MockMultipartFile arquivo = new MockMultipartFile(
                "arquivo",
                "curriculo.exe",
                "application/pdf",
                "not a PDF".getBytes(java.nio.charset.StandardCharsets.US_ASCII)
        );

        assertThatThrownBy(() -> documentoAdmissaoService.enviar(7L, TipoDocumentoAdmissao.OUTRO, arquivo))
                .isInstanceOf(DocumentoAdmissaoInvalidoException.class)
                .hasMessage("Envie um arquivo PDF, JPEG ou PNG válido.");

        verify(colaboradorRepository, never()).findByIdForUpdate(anyLong());
        verify(armazenamentoDocumento, never()).armazenar(any(), any(), anyLong(), any());
    }

    @Test
    void persistsAndCompletesCompensationWhenTheAdmissionTransactionRollsBack() {
        Colaborador colaborador = colaboradorEmAndamento(7L);
        MockMultipartFile arquivo = arquivoPdfValido();
        when(colaboradorRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(colaborador));
        when(auditoriaService.identificadorAtorAtual()).thenReturn("rh.operacional");
        when(documentoAdmissaoRepository.save(any(DocumentoAdmissao.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        documentoAdmissaoService.enviar(7L, TipoDocumentoAdmissao.OUTRO, arquivo);
        String chave = chavePersistida();
        TransactionSynchronizationManager.getSynchronizations().forEach(sincronizacao ->
                sincronizacao.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK)
        );

        verify(compensacaoDocumentoService).registrar(chave);
        verify(armazenamentoDocumento).remover(chave);
        verify(compensacaoDocumentoService).concluir(chave);
    }

    @Test
    void keepsThePersistentCompensationWhenImmediateRemovalFails() {
        Colaborador colaborador = colaboradorEmAndamento(7L);
        MockMultipartFile arquivo = arquivoPdfValido();
        when(colaboradorRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(colaborador));
        when(auditoriaService.identificadorAtorAtual()).thenReturn("rh.operacional");
        when(documentoAdmissaoRepository.save(any(DocumentoAdmissao.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        doThrow(new IllegalStateException("R2 indisponível"))
                .when(armazenamentoDocumento).remover(any(String.class));

        documentoAdmissaoService.enviar(7L, TipoDocumentoAdmissao.OUTRO, arquivo);
        String chave = chavePersistida();
        TransactionSynchronizationManager.getSynchronizations().forEach(sincronizacao ->
                sincronizacao.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK)
        );

        verify(compensacaoDocumentoService).registrar(chave);
        verify(armazenamentoDocumento).remover(chave);
        verify(compensacaoDocumentoService, never()).concluir(any(String.class));
    }

    private MockMultipartFile arquivoPdfValido() {
        return new MockMultipartFile(
                "arquivo",
                "identidade.pdf",
                "application/pdf",
                "%PDF-1.7\nconteudo".getBytes(java.nio.charset.StandardCharsets.US_ASCII)
        );
    }

    private String chavePersistida() {
        ArgumentCaptor<DocumentoAdmissao> captor = ArgumentCaptor.forClass(DocumentoAdmissao.class);
        verify(documentoAdmissaoRepository).save(captor.capture());
        return captor.getValue().getChaveArmazenamento();
    }

    private Colaborador colaboradorEmAndamento(Long id) {
        Colaborador colaborador = new Colaborador(
                "Maria de Souza",
                "11144477735",
                LocalDate.of(1995, 6, 15),
                Sexo.FEMININO,
                EstadoCivil.SOLTEIRO,
                "01001000",
                "Praça da Sé",
                "100",
                null,
                "Sé",
                "São Paulo",
                "SP"
        );
        ReflectionTestUtils.setField(colaborador, "id", id);
        return colaborador;
    }
}
