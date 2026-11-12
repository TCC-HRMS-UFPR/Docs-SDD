package br.ufpr.hrms.modulo.folha_pagamento.repository;

import br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel;
import br.ufpr.hrms.modulo.folha_pagamento.model.Variavel;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// Retorna também os Calculo (subclasse JOINED), já como instâncias de Calculo.
// Consultas de configuração só enxergam ativas (hora_exclusao nula); excluídas seguem referenciadas por uploads.
public interface VariavelRepository extends JpaRepository<Variavel, Long> {

    // Base para montar o DAG do fluxo.
    @Query("""
            select variavel from Variavel variavel
            where variavel.fluxoCalculo.nome = :nomeFluxo and variavel.horaExclusao is null
            """)
    List<Variavel> findAtivasPorFluxo(@Param("nomeFluxo") String nomeFluxo);

    @Query("""
            select variavel from Variavel variavel
            where variavel.fluxoCalculo.nome = :nomeFluxo and variavel.tipo = :tipo and variavel.horaExclusao is null
            """)
    List<Variavel> findAtivasPorFluxoETipo(@Param("nomeFluxo") String nomeFluxo, @Param("tipo") TipoVariavel tipo);

    @Query("""
            select variavel from Variavel variavel
            where variavel.id = :id and variavel.fluxoCalculo.nome = :nomeFluxo and variavel.horaExclusao is null
            """)
    Optional<Variavel> findAtivaPorId(@Param("id") Long id, @Param("nomeFluxo") String nomeFluxo);

    // Checagem amigável no service; o índice parcial uk_variavel_fluxo_calculo_nome_ativa é a garantia real.
    @Query("""
            select count(variavel) > 0 from Variavel variavel
            where variavel.fluxoCalculo.nome = :nomeFluxo and variavel.nome = :nome and variavel.horaExclusao is null
            """)
    boolean existsAtivaComNome(@Param("nomeFluxo") String nomeFluxo, @Param("nome") String nome);

    // Variável já usada em algum upload não pode mudar de tipo.
    @Query("""
            select count(variavel) > 0
            from Variavel variavel
            where variavel.id = :variavelId
              and (exists (select 1 from Entrada entrada where entrada.variavel = variavel)
                   or exists (select 1 from ValorCalculado valor where valor.variavel = variavel))
            """)
    boolean estahEmUsoPorUpload(@Param("variavelId") Long variavelId);
}
