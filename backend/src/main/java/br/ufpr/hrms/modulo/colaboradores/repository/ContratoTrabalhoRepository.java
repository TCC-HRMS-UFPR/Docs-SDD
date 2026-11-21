package br.ufpr.hrms.modulo.colaboradores.repository;

import br.ufpr.hrms.modulo.colaboradores.model.ContratoTrabalho;
import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;
import br.ufpr.hrms.modulo.colaboradores.model.StatusContrato;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ContratoTrabalhoRepository extends JpaRepository<ContratoTrabalho, Long> {

    Optional<ContratoTrabalho> findByMatricula(String matricula);

    Optional<ContratoTrabalho> findFirstByColaboradorIdAndStatusOrderByIdDesc(Long colaboradorId, StatusContrato status);

    Optional<ContratoTrabalho> findFirstByColaboradorIdAndStatusInOrderByIdDesc(
            Long colaboradorId, java.util.Collection<StatusContrato> status);

    @Query("""
            select contrato
            from ContratoTrabalho contrato
            join fetch contrato.colaborador colaborador
            join fetch contrato.cargo
            join fetch contrato.departamento
            where colaborador.status = :statusColaborador
              and contrato.status = :statusContrato
              and contrato.id = (
                  select max(contratoAtual.id)
                  from ContratoTrabalho contratoAtual
                  where contratoAtual.colaborador = colaborador
                    and contratoAtual.status = :statusContrato
              )
            order by colaborador.nomeCompleto asc
            """)
    List<ContratoTrabalho> findAllAtivosComDadosParaResumo(
            @Param("statusColaborador") StatusColaborador statusColaborador,
            @Param("statusContrato") StatusContrato statusContrato
    );

    boolean existsByCargoIdAndStatus(Long cargoId, StatusContrato status);
}
