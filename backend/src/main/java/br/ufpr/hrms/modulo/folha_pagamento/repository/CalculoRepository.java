package br.ufpr.hrms.modulo.folha_pagamento.repository;

import br.ufpr.hrms.modulo.folha_pagamento.model.Calculo;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

// O ID é o da Variavel (herança JOINED): findById(idVariavel).
public interface CalculoRepository extends JpaRepository<Calculo, Long> {

    List<Calculo> findAllByFluxoCalculoNomeAndHoraExclusaoIsNull(String nomeFluxoCalculo);
}
