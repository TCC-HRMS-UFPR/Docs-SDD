package br.ufpr.hrms.modulo.documentos.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Apaga do R2, em lotes, os objetos pendentes. Só roda com o R2 habilitado. */
@Component
@ConditionalOnProperty(prefix = "volsung.documentos.r2", name = "enabled", havingValue = "true")
public class ReconciliadorCompensacaoDocumento {

    private final CompensacaoDocumentoService compensacaoDocumentoService;

    public ReconciliadorCompensacaoDocumento(CompensacaoDocumentoService compensacaoDocumentoService) {
        this.compensacaoDocumentoService = compensacaoDocumentoService;
    }

    @Scheduled(fixedDelayString = "${volsung.documentos.compensacao.fixed-delay:PT5M}")
    public void reconciliar() {
        compensacaoDocumentoService.reconciliarPendencias();
    }
}
