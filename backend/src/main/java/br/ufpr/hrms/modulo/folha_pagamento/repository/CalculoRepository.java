package br.ufpr.hrms.modulo.folha_pagamento.repository;

import br.ufpr.hrms.modulo.folha_pagamento.model.Calculo;
import org.springframework.data.jpa.repository.JpaRepository;

// O ID é o da Variavel (@MapsId): findById(idVariavel).
public interface CalculoRepository extends JpaRepository<Calculo, Long> {

    // REVISAR: descomentar junto com Calculo.etapaFluxo.
    //List<Calculo> findAllByEtapaFluxoId(Long etapaFluxoId);
}
