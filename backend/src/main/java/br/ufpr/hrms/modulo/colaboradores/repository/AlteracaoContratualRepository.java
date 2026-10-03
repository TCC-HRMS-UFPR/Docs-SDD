package br.ufpr.hrms.modulo.colaboradores.repository;

import br.ufpr.hrms.modulo.colaboradores.model.AlteracaoContratual;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlteracaoContratualRepository extends JpaRepository<AlteracaoContratual, Long> {

    List<AlteracaoContratual> findAllByContratoIdOrderByDataInicioDesc(Long contratoId);

    java.util.Optional<AlteracaoContratual> findFirstByContratoIdAndDataFimIsNullOrderByDataInicioDesc(Long contratoId);
}
