package br.ufpr.hrms.modulo.colaboradores.repository;

import br.ufpr.hrms.modulo.colaboradores.model.Departamento;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DepartamentoRepository extends JpaRepository<Departamento, Long> {

    @Query("""
            select departamento from Departamento departamento
            join fetch departamento.estabelecimento unidade
            join fetch unidade.empresa
            left join fetch departamento.departamentoPai
            left join fetch departamento.gestorResponsavel
            order by departamento.nomeDepartamento
            """)
    List<Departamento> findAllComEstruturaInstitucional();

    List<Departamento> findAllByDepartamentoPaiId(Long departamentoPaiId);

    List<Departamento> findAllByGestorResponsavelId(Long gestorResponsavelId);

    boolean existsByDepartamentoPaiIdAndEstabelecimentoIdNot(Long departamentoPaiId, Long estabelecimentoId);
}
