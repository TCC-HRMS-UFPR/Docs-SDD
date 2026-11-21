package br.ufpr.hrms.modulo.documentos.service;

import br.ufpr.hrms.modulo.documentos.model.CompensacaoDocumentoPendente;
import br.ufpr.hrms.modulo.documentos.repository.CompensacaoDocumentoPendenteRepository;
import br.ufpr.hrms.modulo.documentos.storage.ArmazenamentoDocumento;
import java.time.Clock;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Registra no banco os objetos a apagar do R2, para a limpeza sobreviver a um reinício. */
@Service
public class CompensacaoDocumentoService {

    private static final Logger LOGGER = LoggerFactory.getLogger(CompensacaoDocumentoService.class);

    private final CompensacaoDocumentoPendenteRepository pendenciaRepository;
    private final ArmazenamentoDocumento armazenamentoDocumento;
    private final Clock clock;

    public CompensacaoDocumentoService(
            CompensacaoDocumentoPendenteRepository pendenciaRepository,
            ArmazenamentoDocumento armazenamentoDocumento
    ) {
        this.pendenciaRepository = pendenciaRepository;
        this.armazenamentoDocumento = armazenamentoDocumento;
        this.clock = Clock.systemUTC();
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrar(String chaveArmazenamento) {
        if (pendenciaRepository.findByChaveArmazenamento(chaveArmazenamento).isEmpty()) {
            pendenciaRepository.save(new CompensacaoDocumentoPendente(chaveArmazenamento, Instant.now(clock)));
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void enfileirarNaTransacao(String chaveArmazenamento) {
        pendenciaRepository.save(new CompensacaoDocumentoPendente(chaveArmazenamento, Instant.now(clock)));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void compensar(String chaveArmazenamento) {
        registrar(chaveArmazenamento);
        try {
            armazenamentoDocumento.remover(chaveArmazenamento);
            concluir(chaveArmazenamento);
        } catch (RuntimeException exception) {
            LOGGER.error("Falha ao compensar objeto; a pendência será reconciliada ({}).",
                    exception.getClass().getSimpleName());
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void concluir(String chaveArmazenamento) {
        pendenciaRepository.deleteByChaveArmazenamento(chaveArmazenamento);
    }

    public void reconciliarPendencias() {
        pendenciaRepository.findTop100ByOrderByCriadaEmAsc().forEach(pendencia -> {
            try {
                armazenamentoDocumento.remover(pendencia.getChaveArmazenamento());
                concluir(pendencia.getChaveArmazenamento());
            } catch (RuntimeException exception) {
                pendencia.registrarTentativa(Instant.now(clock));
                pendenciaRepository.save(pendencia);
                LOGGER.error(
                        "Falha ao reconciliar pendência de documento; uma nova tentativa será realizada ({}).",
                        exception.getClass().getSimpleName()
                );
            }
        });
    }
}
