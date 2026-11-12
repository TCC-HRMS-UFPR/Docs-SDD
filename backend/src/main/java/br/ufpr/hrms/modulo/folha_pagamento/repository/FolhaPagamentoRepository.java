package br.ufpr.hrms.modulo.folha_pagamento.repository;

import br.ufpr.hrms.modulo.folha_pagamento.model.FolhaPagamento;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// ValorCalculado não tem repository: é salvo em cascata pela folha.
public interface FolhaPagamentoRepository extends JpaRepository<FolhaPagamento, Long> {

    Optional<FolhaPagamento> findByEntradaColaboradorId(Long entradaColaboradorId);

    // Folhas do upload com contrato, valores e variáveis em uma query (os filtros por TipoRubrica usam variavel).
    @Query("""
            select distinct folha
            from FolhaPagamento folha
            join fetch folha.entradaColaborador entradaColaborador
            join fetch entradaColaborador.contrato
            left join fetch folha.valoresCalculados valor
            left join fetch valor.variavel
            where entradaColaborador.upload.id = :uploadId
            """)
    List<FolhaPagamento> findAllComValoresByUploadId(@Param("uploadId") Long uploadId);

    // Total bruto da competência = soma dos proventos; null quando o upload não tem folhas.
    @Query("""
            select sum(folha.totalProventos)
            from FolhaPagamento folha
            where folha.entradaColaborador.upload.id = :uploadId
            """)
    BigDecimal somarProventosPorUploadId(@Param("uploadId") Long uploadId);

    long countByEntradaColaboradorUploadId(Long uploadId);
}
