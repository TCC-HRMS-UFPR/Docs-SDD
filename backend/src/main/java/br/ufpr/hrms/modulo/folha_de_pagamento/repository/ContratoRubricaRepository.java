package br.ufpr.hrms.modulo.folha_de_pagamento.repository;

import br.ufpr.hrms.modulo.folha_de_pagamento.model.ContratoRubrica;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContratoRubricaRepository extends JpaRepository<ContratoRubrica, Long> {

    List<ContratoRubrica> findAllByContratoId(Long contratoId);

    List<ContratoRubrica> findAllByContratoIdAndFimVigenciaIsNull(Long contratoId);

    void deleteByContratoId(Long contratoId);
}
