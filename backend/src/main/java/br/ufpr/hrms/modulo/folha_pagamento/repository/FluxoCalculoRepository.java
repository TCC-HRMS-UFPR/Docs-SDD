package br.ufpr.hrms.modulo.folha_pagamento.repository;

import br.ufpr.hrms.modulo.folha_pagamento.model.FluxoCalculo;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

// ID é o nome (String): findById(nome).
public interface FluxoCalculoRepository extends JpaRepository<FluxoCalculo, String> {

    // Ao criar uma competência, abre-se um status para cada fluxo habilitado.
    List<FluxoCalculo> findAllByFlagHabilitadoTrue();
}
