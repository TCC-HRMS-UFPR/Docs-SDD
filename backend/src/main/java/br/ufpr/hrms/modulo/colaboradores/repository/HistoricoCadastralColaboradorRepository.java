package br.ufpr.hrms.modulo.colaboradores.repository;

import br.ufpr.hrms.modulo.colaboradores.model.HistoricoCadastralColaborador;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HistoricoCadastralColaboradorRepository extends JpaRepository<HistoricoCadastralColaborador, Long> {

    List<HistoricoCadastralColaborador> findAllByColaboradorIdOrderByAlteradoEmDesc(Long colaboradorId);
}
