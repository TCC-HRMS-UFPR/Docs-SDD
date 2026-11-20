package br.ufpr.hrms.modulo.folha_pagamento.repository;

import br.ufpr.hrms.modulo.folha_pagamento.model.Competencia;
import br.ufpr.hrms.modulo.folha_pagamento.model.FolhaPagamento;
import br.ufpr.hrms.modulo.folha_pagamento.model.Mes;
import br.ufpr.hrms.modulo.folha_pagamento.model.StatusCompetencia;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoCompetencia;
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

    // Folhas do colaborador no upload selecionado de uma competência publicada.
    @Query("""
            select distinct folha
            from FolhaPagamento folha
            join fetch folha.entradaColaborador entradaColaborador
            join fetch entradaColaborador.contrato contrato
            left join fetch folha.valoresCalculados valor
            left join fetch valor.variavel
            join entradaColaborador.upload upload
            join upload.statusCompetenciaFluxoCalculo status
            where status.uploadUtilizado = upload
              and status.status = :publicada
              and status.fluxoCalculo.nome = :fluxo
              and status.competencia.ano = :ano
              and status.competencia.mes = :mes
              and status.competencia.tipo = :tipo
              and contrato.colaborador.id = :idColaborador
            """)
    List<FolhaPagamento> findAllPublicadasDoColaborador(
            @Param("fluxo") String fluxo,
            @Param("publicada") StatusCompetencia publicada,
            @Param("ano") Integer ano,
            @Param("mes") Mes mes,
            @Param("tipo") TipoCompetencia tipo,
            @Param("idColaborador") Long idColaborador);

    @Query("""
            select distinct status.competencia
            from FolhaPagamento folha
            join folha.entradaColaborador entradaColaborador
            join entradaColaborador.upload upload
            join upload.statusCompetenciaFluxoCalculo status
            where status.uploadUtilizado = upload
              and status.status = :publicada
              and status.fluxoCalculo.nome = :fluxo
              and entradaColaborador.contrato.colaborador.id = :idColaborador
            """)
    List<Competencia> findCompetenciasPublicadas(
            @Param("fluxo") String fluxo,
            @Param("publicada") StatusCompetencia publicada,
            @Param("idColaborador") Long idColaborador);

    // Total bruto da competência = soma dos proventos; null quando o upload não tem folhas.
    @Query("""
            select sum(folha.totalProventos)
            from FolhaPagamento folha
            where folha.entradaColaborador.upload.id = :uploadId
            """)
    BigDecimal somarProventosPorUploadId(@Param("uploadId") Long uploadId);

    long countByEntradaColaboradorUploadId(Long uploadId);
}
