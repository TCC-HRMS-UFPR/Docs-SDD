package br.ufpr.hrms.modulo.folha_pagamento.repository;

import br.ufpr.hrms.modulo.folha_pagamento.model.EntradaContratual;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// Linhas criadas pelo módulo colaboradores; só as ativas (hora_exclusao nula) entram no cálculo.
public interface EntradaContratualRepository extends JpaRepository<EntradaContratual, Long> {

    // Valores CONTRATUAL do contrato no cálculo; variavel já carregada para casar com os nós.
    @EntityGraph(attributePaths = "variavel")
    List<EntradaContratual> findAllByContratoIdAndHoraExclusaoIsNull(Long contratoId);

    boolean existsByContratoIdAndVariavelIdAndHoraExclusaoIsNull(Long contratoId, Long variavelId);

    boolean existsByVariavelIdAndHoraExclusaoIsNull(Long variavelId);

    // Linha já usada em alguma folha calculada: editar o valor exige uma nova linha.
    @Query("select count(valor) > 0 from ValorCalculado valor where valor.entradaContratual.id = :entradaContratualId")
    boolean foiUsadaEmCalculo(@Param("entradaContratualId") Long entradaContratualId);

    // Exclusão lógica em cascata a partir da variável; flush antes para não perder alterações pendentes.
    @Modifying(flushAutomatically = true)
    @Query("""
            update EntradaContratual entrada
            set entrada.horaExclusao = :hora
            where entrada.variavel.id = :variavelId and entrada.horaExclusao is null
            """)
    int excluirPorVariavel(@Param("variavelId") Long variavelId, @Param("hora") OffsetDateTime hora);
}
