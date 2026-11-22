package br.ufpr.hrms.modulo.colaboradores.repository;

import br.ufpr.hrms.modulo.colaboradores.model.Empresa;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmpresaRepository extends JpaRepository<Empresa, Long> {

    boolean existsByCnpjPrincipal(String cnpjPrincipal);

    boolean existsByCnpjPrincipalAndIdNot(String cnpjPrincipal, Long id);
}
