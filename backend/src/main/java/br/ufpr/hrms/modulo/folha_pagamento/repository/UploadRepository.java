package br.ufpr.hrms.modulo.folha_pagamento.repository;

import br.ufpr.hrms.modulo.folha_pagamento.model.Upload;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UploadRepository extends JpaRepository<Upload, Long> {

    List<Upload> findAllByStatusCompetenciaFluxoCalculoIdOrderByHorarioDesc(Long statusCompetenciaFluxoCalculoId);

    // REVISAR: descomentar junto com StatusCompetenciaFluxoCalculo.fluxoCalculo.
    //@Query("""
    //        select upload
    //        from Upload upload
    //        join upload.statusCompetenciaFluxoCalculo status
    //        join status.competencia competencia
    //        where competencia.ano = :ano
    //          and competencia.mes = :mes
    //          and competencia.tipo = :tipo
    //          and status.fluxoCalculo.nome = :nomeFluxoCalculo
    //        order by upload.horario desc
    //        """)
    //List<Upload> findAllPorCompetenciaEFluxo(
    //        @Param("ano") Integer ano,
    //        @Param("mes") Mes mes,
    //        @Param("tipo") TipoCompetencia tipo,
    //        @Param("nomeFluxoCalculo") String nomeFluxoCalculo
    //);
}
