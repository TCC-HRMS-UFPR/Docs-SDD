package br.ufpr.hrms.modulo.folha_pagamento.repository;

import br.ufpr.hrms.modulo.folha_pagamento.model.EntradaColaborador;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EntradaColaboradorRepository extends JpaRepository<EntradaColaborador, Long> {

    // Detalhe do upload em uma query. Parte de EntradaColaborador, e não de Upload,
    // porque buscar as duas List (bags) juntas gera MultipleBagFetchException.
    @Query("""
            select distinct entradaColaborador
            from EntradaColaborador entradaColaborador
            left join fetch entradaColaborador.entradas entrada
            left join fetch entrada.variavel
            where entradaColaborador.upload.id = :uploadId
            """)
    List<EntradaColaborador> findAllComEntradasByUploadId(@Param("uploadId") Long uploadId);

    // REVISAR: descomentar junto com EntradaColaborador.contrato (matrícula fica no contrato).
    //Optional<EntradaColaborador> findByUploadIdAndContratoMatricula(Long uploadId, String matricula);
}
