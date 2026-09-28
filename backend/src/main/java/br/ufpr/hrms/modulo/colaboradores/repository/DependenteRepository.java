package br.ufpr.hrms.modulo.colaboradores.repository;

import br.ufpr.hrms.modulo.colaboradores.model.Dependente;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DependenteRepository extends JpaRepository<Dependente, Long> {
    List<Dependente> findByColaboradorId(Long colaboradorId);
}
