package br.ufpr.hrms.modulo.colaboradores.repository;

import br.ufpr.hrms.modulo.colaboradores.model.ContratoTrabalho;
import br.ufpr.hrms.modulo.colaboradores.model.StatusContrato;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContratoTrabalhoRepository extends JpaRepository<ContratoTrabalho, Long> {

    Optional<ContratoTrabalho> findFirstByColaboradorIdAndStatusOrderByIdDesc(Long colaboradorId, StatusContrato status);

    boolean existsByCargoIdAndStatus(Long cargoId, StatusContrato status);
}
