package br.ufpr.hrms.modulo.folha_pagamento.repository;

import br.ufpr.hrms.modulo.folha_pagamento.model.Mes;
import br.ufpr.hrms.modulo.folha_pagamento.model.StatusCompetenciaFluxoCalculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoCompetencia;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StatusCompetenciaFluxoCalculoRepository extends JpaRepository<StatusCompetenciaFluxoCalculo, Long> {

    List<StatusCompetenciaFluxoCalculo> findAllByCompetenciaId(Long competenciaId);

    // Listagem de competências do fluxo: competência e upload selecionado na mesma query.
    @EntityGraph(attributePaths = {"competencia", "uploadUtilizado"})
    List<StatusCompetenciaFluxoCalculo> findAllByFluxoCalculoNome(String nomeFluxoCalculo);

    // Par (competência, fluxo) da uk_status_competencia_fluxo_calculo.
    Optional<StatusCompetenciaFluxoCalculo> findByCompetenciaIdAndFluxoCalculoNome(
            Long competenciaId, String nomeFluxoCalculo);

    boolean existsByCompetenciaIdAndFluxoCalculoNome(Long competenciaId, String nomeFluxoCalculo);

    // Como a API identifica a competência: fluxo + ano + mês + tipo.
    @EntityGraph(attributePaths = {"competencia", "uploadUtilizado"})
    Optional<StatusCompetenciaFluxoCalculo> findByFluxoCalculoNomeAndCompetenciaAnoAndCompetenciaMesAndCompetenciaTipo(
            String nomeFluxoCalculo, Integer ano, Mes mes, TipoCompetencia tipo);
}
