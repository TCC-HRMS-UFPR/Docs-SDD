package br.ufpr.hrms.modulo.folha_pagamento.repository;

import br.ufpr.hrms.modulo.folha_pagamento.model.Mes;
import br.ufpr.hrms.modulo.folha_pagamento.model.StatusUpload;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoCompetencia;
import br.ufpr.hrms.modulo.folha_pagamento.model.Upload;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UploadRepository extends JpaRepository<Upload, Long> {

    List<Upload> findAllByStatusCompetenciaFluxoCalculoIdOrderByHorarioDesc(Long statusCompetenciaFluxoCalculoId);

    // Recusa um novo upload enquanto outro ainda está CALCULANDO.
    boolean existsByStatusCompetenciaFluxoCalculoIdAndStatus(Long statusCompetenciaFluxoCalculoId, StatusUpload status);

    // Competência só pode ser excluída sem uploads (em qualquer fluxo).
    boolean existsByStatusCompetenciaFluxoCalculoCompetenciaId(Long competenciaId);

    // Retomada após reinício: uploads que ficaram CALCULANDO (com o responsável, para identificar o ator).
    @EntityGraph(attributePaths = "colaboradorResponsavel")
    List<Upload> findAllByStatusOrderByHorario(StatusUpload status);

    @Query("""
            select upload
            from Upload upload
            join upload.statusCompetenciaFluxoCalculo status
            join status.competencia competencia
            where competencia.ano = :ano
              and competencia.mes = :mes
              and competencia.tipo = :tipo
              and status.fluxoCalculo.nome = :nomeFluxoCalculo
            order by upload.horario desc
            """)
    List<Upload> findAllPorCompetenciaEFluxo(
            @Param("ano") Integer ano,
            @Param("mes") Mes mes,
            @Param("tipo") TipoCompetencia tipo,
            @Param("nomeFluxoCalculo") String nomeFluxoCalculo
    );
}
