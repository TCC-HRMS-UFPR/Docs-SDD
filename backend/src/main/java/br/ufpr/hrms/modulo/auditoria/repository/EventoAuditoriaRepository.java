package br.ufpr.hrms.modulo.auditoria.repository;

import br.ufpr.hrms.modulo.auditoria.model.EventoAuditoria;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventoAuditoriaRepository extends JpaRepository<EventoAuditoria, Long> {

    Page<EventoAuditoria> findAllByOrderByOcorridoEmDescIdDesc(Pageable pageable);
}
