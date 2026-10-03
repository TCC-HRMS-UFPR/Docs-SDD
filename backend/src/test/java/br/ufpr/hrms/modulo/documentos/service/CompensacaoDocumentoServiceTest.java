package br.ufpr.hrms.modulo.documentos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.ufpr.hrms.modulo.documentos.model.CompensacaoDocumentoPendente;
import br.ufpr.hrms.modulo.documentos.repository.CompensacaoDocumentoPendenteRepository;
import br.ufpr.hrms.modulo.documentos.storage.ArmazenamentoDocumento;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class CompensacaoDocumentoServiceTest {

    @Mock
    private CompensacaoDocumentoPendenteRepository pendenciaRepository;

    @Mock
    private ArmazenamentoDocumento armazenamentoDocumento;

    @InjectMocks
    private CompensacaoDocumentoService compensacaoDocumentoService;

    @Test
    void storesOnlyTheOpaqueKeyForAnUnresolvedCompensation() {
        String chave = "admissoes/7/outro/2f346b18-1771-4b61-8d1d-5b6cfef35d85";
        when(pendenciaRepository.findByChaveArmazenamento(chave)).thenReturn(Optional.empty());

        compensacaoDocumentoService.registrar(chave);

        ArgumentCaptor<CompensacaoDocumentoPendente> captor = ArgumentCaptor.forClass(CompensacaoDocumentoPendente.class);
        verify(pendenciaRepository).save(captor.capture());
        assertThat(captor.getValue().getChaveArmazenamento()).isEqualTo(chave);
        assertThat(captor.getValue().getTentativas()).isZero();
    }

    @Test
    void doesNotDuplicateAnExistingPendingCompensation() {
        String chave = "admissoes/7/outro/2f346b18-1771-4b61-8d1d-5b6cfef35d85";
        when(pendenciaRepository.findByChaveArmazenamento(chave))
                .thenReturn(Optional.of(new CompensacaoDocumentoPendente(chave, Instant.now())));

        compensacaoDocumentoService.registrar(chave);

        verify(pendenciaRepository, never()).save(any());
    }

    @Test
    void removesTheObjectAndItsPendingCompensationDuringReconciliation() {
        CompensacaoDocumentoPendente pendencia = pendencia("admissoes/7/outro/pendente");
        when(pendenciaRepository.findTop100ByOrderByCriadaEmAsc()).thenReturn(List.of(pendencia));

        compensacaoDocumentoService.reconciliarPendencias();

        verify(armazenamentoDocumento).remover(pendencia.getChaveArmazenamento());
        verify(pendenciaRepository).deleteByChaveArmazenamento(pendencia.getChaveArmazenamento());
    }

    @Test
    void retainsThePendingCompensationAndRecordsAnAttemptWhenStorageIsUnavailable() {
        CompensacaoDocumentoPendente pendencia = pendencia("admissoes/7/outro/pendente");
        when(pendenciaRepository.findTop100ByOrderByCriadaEmAsc()).thenReturn(List.of(pendencia));
        doThrow(new IllegalStateException("R2 indisponível"))
                .when(armazenamentoDocumento).remover(eq(pendencia.getChaveArmazenamento()));

        compensacaoDocumentoService.reconciliarPendencias();

        assertThat(pendencia.getTentativas()).isEqualTo(1);
        verify(pendenciaRepository).save(pendencia);
        verify(pendenciaRepository, never()).deleteByChaveArmazenamento(any());
    }

    private CompensacaoDocumentoPendente pendencia(String chave) {
        CompensacaoDocumentoPendente pendencia = new CompensacaoDocumentoPendente(chave, Instant.now());
        ReflectionTestUtils.setField(pendencia, "id", 3L);
        return pendencia;
    }
}
