package br.ufpr.hrms.modulo.auditoria.service;

import br.ufpr.hrms.modulo.auditoria.DTO.EventoAuditoriaResponse;
import br.ufpr.hrms.modulo.auditoria.DTO.PaginaEventosAuditoriaResponse;
import br.ufpr.hrms.modulo.auditoria.model.EventoAuditoria;
import br.ufpr.hrms.modulo.auditoria.repository.EventoAuditoriaRepository;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Leitura da trilha de auditoria (HU045/HU046), mais recente primeiro.
@Service
public class ConsultaAuditoriaService {

    static final int TAMANHO_MAXIMO = 100;

    private final EventoAuditoriaRepository eventoAuditoriaRepository;
    private final NomeAtorService nomeAtorService;

    public ConsultaAuditoriaService(
            EventoAuditoriaRepository eventoAuditoriaRepository,
            NomeAtorService nomeAtorService
    ) {
        this.eventoAuditoriaRepository = eventoAuditoriaRepository;
        this.nomeAtorService = nomeAtorService;
    }

    @Transactional(readOnly = true)
    public PaginaEventosAuditoriaResponse listar(int pagina, int tamanho) {
        int paginaValida = Math.max(pagina, 0);
        int tamanhoValido = Math.clamp(tamanho, 1, TAMANHO_MAXIMO);
        Page<EventoAuditoria> eventos = eventoAuditoriaRepository
                .findAllByOrderByOcorridoEmDescIdDesc(PageRequest.of(paginaValida, tamanhoValido));

        // O ator é o "sub" da conta; quando a conta é de um colaborador, mostra o nome.
        Set<String> atores = eventos.stream().map(EventoAuditoria::getAtorId).collect(Collectors.toSet());
        Map<String, String> nomes = nomeAtorService.nomes(atores);

        return new PaginaEventosAuditoriaResponse(
                eventos.stream().map(evento -> new EventoAuditoriaResponse(
                        evento.getId(),
                        evento.getOcorridoEm(),
                        evento.getAtorId(),
                        nomes.get(evento.getAtorId()),
                        evento.getAcao(),
                        evento.getEntidade(),
                        evento.getEntidadeId(),
                        evento.getDetalhe()
                )).toList(),
                eventos.getNumber(),
                eventos.getSize(),
                eventos.getTotalElements(),
                eventos.getTotalPages()
        );
    }
}
