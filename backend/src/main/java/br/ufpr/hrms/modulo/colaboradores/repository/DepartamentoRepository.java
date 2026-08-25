package br.ufpr.hrms.modulo.colaboradores.repository;


import br.ufpr.hrms.modulo.colaboradores.model.Departamento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DepartamentoRepository extends JpaRepository<Departamento, Long> {
}