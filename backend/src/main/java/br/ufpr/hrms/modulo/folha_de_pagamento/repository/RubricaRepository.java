package br.ufpr.hrms.modulo.folha_de_pagamento.repository;

import br.ufpr.hrms.modulo.folha_de_pagamento.model.Rubrica;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RubricaRepository extends JpaRepository<Rubrica, Long> {
}