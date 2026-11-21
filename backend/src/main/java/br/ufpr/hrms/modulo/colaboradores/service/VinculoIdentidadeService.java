package br.ufpr.hrms.modulo.colaboradores.service;

import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;
import br.ufpr.hrms.modulo.colaboradores.repository.ColaboradorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

// Vínculo de um colaborador ativo, ainda sem conta, à conta do Keycloak que fez login.
// Transação própria: quem chama costuma estar numa transação somente leitura (consulta de folhas).
@Service
public class VinculoIdentidadeService {

    private final ColaboradorRepository colaboradorRepository;

    public VinculoIdentidadeService(ColaboradorRepository colaboradorRepository) {
        this.colaboradorRepository = colaboradorRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean vincularSeAusente(Long colaboradorId, String identidadeId) {
        return colaboradorRepository.vincularIdentidadeSeAusente(
                colaboradorId, identidadeId, StatusColaborador.ATIVO) == 1;
    }
}
