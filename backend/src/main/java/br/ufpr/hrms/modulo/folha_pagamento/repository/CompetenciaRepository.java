package br.ufpr.hrms.modulo.folha_pagamento.repository;

import br.ufpr.hrms.modulo.folha_pagamento.model.Competencia;
import br.ufpr.hrms.modulo.folha_pagamento.model.Mes;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoCompetencia;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompetenciaRepository extends JpaRepository<Competencia, Long> {

    Optional<Competencia> findByAnoAndMesAndTipo(Integer ano, Mes mes, TipoCompetencia tipo);

    // Checagem amigável no service; a uk_competencia_ano_mes_tipo é a garantia real.
    boolean existsByAnoAndMesAndTipo(Integer ano, Mes mes, TipoCompetencia tipo);
}
