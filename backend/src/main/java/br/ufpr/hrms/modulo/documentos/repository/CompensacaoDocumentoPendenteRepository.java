package br.ufpr.hrms.modulo.documentos.repository;

import br.ufpr.hrms.modulo.documentos.model.CompensacaoDocumentoPendente;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

public interface CompensacaoDocumentoPendenteRepository
        extends JpaRepository<CompensacaoDocumentoPendente, Long> {

    Optional<CompensacaoDocumentoPendente> findByChaveArmazenamento(String chaveArmazenamento);

    List<CompensacaoDocumentoPendente> findTop100ByOrderByCriadaEmAsc();

    @Transactional
    long deleteByChaveArmazenamento(String chaveArmazenamento);
}
