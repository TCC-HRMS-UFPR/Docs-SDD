package br.ufpr.hrms.modulo.colaboradores.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import br.ufpr.hrms.modulo.colaboradores.model.Departamento;
import br.ufpr.hrms.modulo.colaboradores.repository.DepartamentoRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class EscopoOrganizacionalServiceTest {

    @Mock
    private DepartamentoRepository departamentoRepository;

    @InjectMocks
    private EscopoOrganizacionalService service;

    @Test
    void includesManagedDepartmentsAndEveryDescendant() {
        Departamento diretoria = departamento(1L);
        Departamento gerencia = departamento(2L);
        Departamento equipe = departamento(3L);

        when(departamentoRepository.findAllByGestorResponsavelId(10L)).thenReturn(List.of(diretoria));
        when(departamentoRepository.findAllByDepartamentoPaiId(1L)).thenReturn(List.of(gerencia));
        when(departamentoRepository.findAllByDepartamentoPaiId(2L)).thenReturn(List.of(equipe));
        when(departamentoRepository.findAllByDepartamentoPaiId(3L)).thenReturn(List.of());

        assertThat(service.departamentosSobGestao(10L)).containsExactlyInAnyOrder(1L, 2L, 3L);
        assertThat(service.gestorPodeAcessarDepartamento(10L, 3L)).isTrue();
        assertThat(service.gestorPodeAcessarDepartamento(10L, 99L)).isFalse();
    }

    @Test
    void toleratesAnInvalidPersistedCycleWithoutExpandingTheScopeIndefinitely() {
        Departamento departamento = departamento(1L);

        when(departamentoRepository.findAllByGestorResponsavelId(10L)).thenReturn(List.of(departamento));
        when(departamentoRepository.findAllByDepartamentoPaiId(1L)).thenReturn(List.of(departamento));

        assertThat(service.departamentosSobGestao(10L)).containsExactly(1L);
    }

    private Departamento departamento(Long id) {
        Departamento departamento = new Departamento();
        ReflectionTestUtils.setField(departamento, "id", id);
        return departamento;
    }
}
