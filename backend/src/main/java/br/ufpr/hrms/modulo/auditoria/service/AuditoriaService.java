package br.ufpr.hrms.modulo.auditoria.service;

import br.ufpr.hrms.modulo.auditoria.model.EventoAuditoria;
import br.ufpr.hrms.modulo.auditoria.repository.EventoAuditoriaRepository;
import java.time.Clock;
import java.time.Instant;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class AuditoriaService {

    private static final String ATOR_SISTEMA = "sistema";

    private final EventoAuditoriaRepository eventoAuditoriaRepository;
    private final Clock clock;

    public AuditoriaService(EventoAuditoriaRepository eventoAuditoriaRepository) {
        this.eventoAuditoriaRepository = eventoAuditoriaRepository;
        this.clock = Clock.systemUTC();
    }

    public void registrar(String acao, String entidade, Long entidadeId) {
        registrar(acao, entidade, entidadeId, null);
    }

    public void registrar(String acao, String entidade, Long entidadeId, String detalhe) {
        eventoAuditoriaRepository.save(new EventoAuditoria(
                Instant.now(clock),
                atorAtual(),
                acao,
                entidade,
                entidadeId,
                detalhe
        ));
    }

    public String identificadorAtorAtual() {
        return atorAtual();
    }

    private String atorAtual() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || authentication.getName() == null) {
            return ATOR_SISTEMA;
        }
        return authentication.getName();
    }
}
