package br.ufpr.hrms.modulo.colaboradores.service;

import br.ufpr.hrms.modulo.colaboradores.model.Departamento;
import br.ufpr.hrms.modulo.colaboradores.repository.DepartamentoRepository;
import java.util.ArrayDeque;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class EscopoOrganizacionalService {

    private final DepartamentoRepository departamentoRepository;

    public EscopoOrganizacionalService(DepartamentoRepository departamentoRepository) {
        this.departamentoRepository = departamentoRepository;
    }

    public boolean gestorPodeAcessarDepartamento(Long gestorResponsavelId, Long departamentoAlvoId) {
        return departamentosSobGestao(gestorResponsavelId).contains(departamentoAlvoId);
    }

    public Set<Long> departamentosSobGestao(Long gestorResponsavelId) {
        Set<Long> departamentosNoEscopo = new LinkedHashSet<>();
        ArrayDeque<Departamento> pendentes = new ArrayDeque<>(
                departamentoRepository.findAllByGestorResponsavelId(gestorResponsavelId)
        );

        while (!pendentes.isEmpty()) {
            Departamento departamento = pendentes.removeFirst();
            if (!departamentosNoEscopo.add(departamento.getId())) {
                continue;
            }
            pendentes.addAll(departamentoRepository.findAllByDepartamentoPaiId(departamento.getId()));
        }

        return Set.copyOf(departamentosNoEscopo);
    }
}
