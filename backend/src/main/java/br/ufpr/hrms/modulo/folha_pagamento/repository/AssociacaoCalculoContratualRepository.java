package br.ufpr.hrms.modulo.folha_pagamento.repository;

import br.ufpr.hrms.modulo.folha_pagamento.model.AssociacaoCalculoContratual;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// Linhas criadas pelo módulo colaboradores; só as ativas (hora_exclusao nula) habilitam o cálculo.
public interface AssociacaoCalculoContratualRepository extends JpaRepository<AssociacaoCalculoContratual, Long> {

    // CALCULO_CONTRATUAL habilitados para o contrato; calculo já carregado para pegar o nome.
    @EntityGraph(attributePaths = "calculo")
    List<AssociacaoCalculoContratual> findAllByContratoIdAndHoraExclusaoIsNull(Long contratoId);

    boolean existsByContratoIdAndCalculoIdAndHoraExclusaoIsNull(Long contratoId, Long calculoId);

    boolean existsByCalculoIdAndHoraExclusaoIsNull(Long calculoId);

    // Exclusão lógica em cascata a partir do cálculo; flush antes para não perder alterações pendentes.
    @Modifying(flushAutomatically = true)
    @Query("""
            update AssociacaoCalculoContratual associacao
            set associacao.horaExclusao = :hora
            where associacao.calculo.id = :calculoId and associacao.horaExclusao is null
            """)
    int excluirPorCalculo(@Param("calculoId") Long calculoId, @Param("hora") OffsetDateTime hora);
}
