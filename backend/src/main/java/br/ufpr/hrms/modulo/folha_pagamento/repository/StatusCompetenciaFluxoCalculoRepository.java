package br.ufpr.hrms.modulo.folha_pagamento.repository;

import br.ufpr.hrms.modulo.folha_pagamento.model.StatusCompetenciaFluxoCalculo;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StatusCompetenciaFluxoCalculoRepository extends JpaRepository<StatusCompetenciaFluxoCalculo, Long> {

    List<StatusCompetenciaFluxoCalculo> findAllByCompetenciaId(Long competenciaId);

    // REVISAR: descomentar junto com StatusCompetenciaFluxoCalculo.fluxoCalculo.
    //List<StatusCompetenciaFluxoCalculo> findAllByFluxoCalculoNome(String nomeFluxoCalculo);

    // REVISAR: par (competência, fluxo) da unique constraint.
    //Optional<StatusCompetenciaFluxoCalculo> findByCompetenciaIdAndFluxoCalculoNome(Long competenciaId, String nomeFluxoCalculo);

    //boolean existsByCompetenciaIdAndFluxoCalculoNome(Long competenciaId, String nomeFluxoCalculo);
}
