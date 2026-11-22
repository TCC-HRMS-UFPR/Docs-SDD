package br.ufpr.hrms.modulo.colaboradores.repository;

import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ColaboradorRepository extends JpaRepository<Colaborador, Long> {
    Optional<Colaborador> findByCpf(String cpf);

    List<Colaborador> findAllByStatusOrderByNomeCompletoAsc(StatusColaborador status);

    boolean existsByCpfAndStatusNot(String cpf, StatusColaborador status);

    boolean existsByEmailPessoalAndIdNot(String emailPessoal, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select colaborador from Colaborador colaborador where colaborador.id = :id")
    Optional<Colaborador> findByIdForUpdate(@Param("id") Long id);

    Optional<Colaborador> findByIdentidadeId(String identidadeId);

    List<Colaborador> findAllByIdentidadeIdIn(Collection<String> identidadesId);

    // Só grava se o colaborador ainda não tem conta vinculada: dois primeiros logins não se sobrescrevem.
    @Modifying
    @Query("""
            update Colaborador colaborador set colaborador.identidadeId = :identidadeId
            where colaborador.id = :id and colaborador.identidadeId is null and colaborador.status = :status
            """)
    int vincularIdentidadeSeAusente(
            @Param("id") Long id,
            @Param("identidadeId") String identidadeId,
            @Param("status") StatusColaborador status
    );
}
