package br.ufpr.hrms.modulo.colaboradores.repository;

import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ColaboradorRepository extends JpaRepository<Colaborador, Long> {
    Optional<Colaborador> findByCpf(String cpf);

    boolean existsByCpfAndStatusNot(String cpf, StatusColaborador status);

    boolean existsByEmailCorporativoAndIdNot(String emailCorporativo, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select colaborador from Colaborador colaborador where colaborador.id = :id")
    Optional<Colaborador> findByIdForUpdate(@Param("id") Long id);
}
