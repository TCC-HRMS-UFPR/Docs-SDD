package br.ufpr.hrms.modulo.folha_pagamento.repository;

import br.ufpr.hrms.modulo.folha_pagamento.model.EntradaContratual;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EntradaContratualRepository extends JpaRepository<EntradaContratual, Long> {

    List<EntradaContratual> findAllByVariavelId(Long variavelId);

    // REVISAR: descomentar junto com EntradaContratual.contrato.
    //List<EntradaContratual> findAllByContratoId(Long contratoId);

    //boolean existsByContratoIdAndVariavelId(Long contratoId, Long variavelId);
}
