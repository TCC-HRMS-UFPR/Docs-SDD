package br.ufpr.hrms.modulo.colaboradores.repository;

import br.ufpr.hrms.modulo.colaboradores.model.Departamento;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepartamentoRepository extends JpaRepository<Departamento, Long> {

    List<Departamento> findAllByDepartamentoPaiId(Long departamentoPaiId);

    List<Departamento> findAllByGestorResponsavelId(Long gestorResponsavelId);

    boolean existsByDepartamentoPaiIdAndEstabelecimentoIdNot(Long departamentoPaiId, Long estabelecimentoId);
}
