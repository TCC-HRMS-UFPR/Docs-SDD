package br.ufpr.hrms.modulo.auditoria.repository;

import br.ufpr.hrms.modulo.auditoria.model.EventoAuditoria;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventoAuditoriaRepository extends JpaRepository<EventoAuditoria, Long> {
}
