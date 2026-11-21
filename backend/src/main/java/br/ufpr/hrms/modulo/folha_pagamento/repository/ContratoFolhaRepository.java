package br.ufpr.hrms.modulo.folha_pagamento.repository;

import br.ufpr.hrms.modulo.colaboradores.model.ContratoTrabalho;
import br.ufpr.hrms.modulo.colaboradores.model.StatusContrato;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

// Leituras de ContratoTrabalho que só a folha usa; evita mexer no repository do módulo colaboradores.
public interface ContratoFolhaRepository extends Repository<ContratoTrabalho, Long> {

    List<ContratoTrabalho> findAllByMatriculaIn(Collection<String> matriculas);

    @Query("""
            select contrato.matricula
            from ContratoTrabalho contrato
            where contrato.status in :status
              and contrato.matricula is not null
            order by contrato.matricula
            """)
    List<String> findMatriculasPorStatus(@Param("status") Collection<StatusContrato> status);
}
