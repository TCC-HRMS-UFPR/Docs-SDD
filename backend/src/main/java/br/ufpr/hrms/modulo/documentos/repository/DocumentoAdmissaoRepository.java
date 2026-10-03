package br.ufpr.hrms.modulo.documentos.repository;

import br.ufpr.hrms.modulo.documentos.model.DocumentoAdmissao;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentoAdmissaoRepository extends JpaRepository<DocumentoAdmissao, Long> {

    List<DocumentoAdmissao> findAllByColaboradorIdOrderByEnviadoEmDesc(Long colaboradorId);

    Optional<DocumentoAdmissao> findByIdAndColaboradorId(Long id, Long colaboradorId);
}
