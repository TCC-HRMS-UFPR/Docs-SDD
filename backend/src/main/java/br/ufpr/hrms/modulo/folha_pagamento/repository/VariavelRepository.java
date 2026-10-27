package br.ufpr.hrms.modulo.folha_pagamento.repository;

import br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel;
import br.ufpr.hrms.modulo.folha_pagamento.model.Variavel;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VariavelRepository extends JpaRepository<Variavel, Long> {

    List<Variavel> findAllByTipo(TipoVariavel tipo);

    // REVISAR: descomentar junto com Variavel.fluxoCalculo.
    //List<Variavel> findAllByFluxoCalculoNomeAndTipo(String nomeFluxoCalculo, TipoVariavel tipo);
}
