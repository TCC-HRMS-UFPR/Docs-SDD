package br.ufpr.hrms.modulo.colaboradores.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.ufpr.hrms.exception.HierarquiaDepartamentoInvalidaException;
import br.ufpr.hrms.modulo.colaboradores.DTO.DepartamentoDTO;
import br.ufpr.hrms.modulo.colaboradores.DTO.DepartamentoMapper;
import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.model.Departamento;
import br.ufpr.hrms.modulo.colaboradores.model.Estabelecimento;
import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;
import br.ufpr.hrms.modulo.colaboradores.repository.ColaboradorRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.DepartamentoRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.EstabelecimentoRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class DepartamentoServiceTest {

    @Mock
    private DepartamentoRepository departamentoRepository;

    @Mock
    private EstabelecimentoRepository estabelecimentoRepository;

    @Mock
    private ColaboradorRepository colaboradorRepository;

    @Mock
    private DepartamentoMapper mapper;

    @InjectMocks
    private DepartamentoService service;

    @Test
    void createsDepartmentWithParentAndActiveManager() {
        Departamento departamento = new Departamento();
        Estabelecimento estabelecimento = estabelecimento(10L);
        Departamento pai = departamento(2L, estabelecimento, null);
        Colaborador gestor = gestor(StatusColaborador.ATIVO);
        DepartamentoDTO dto = dto(null, 2L, 7L);

        when(mapper.toEntity(dto)).thenReturn(departamento);
        when(estabelecimentoRepository.findById(10L)).thenReturn(Optional.of(estabelecimento));
        when(departamentoRepository.findById(2L)).thenReturn(Optional.of(pai));
        when(colaboradorRepository.findById(7L)).thenReturn(Optional.of(gestor));
        when(departamentoRepository.save(departamento)).thenReturn(departamento);
        when(mapper.toDto(departamento)).thenReturn(dto);

        service.criar(dto);

        assertThat(departamento.getEstabelecimento()).isSameAs(estabelecimento);
        assertThat(departamento.getDepartamentoPai()).isSameAs(pai);
        assertThat(departamento.getGestorResponsavel()).isSameAs(gestor);
    }

    @Test
    void rejectsParentFromAnotherEstablishment() {
        Departamento departamento = new Departamento();
        Estabelecimento estabelecimento = estabelecimento(10L);
        Departamento paiDeOutroEstabelecimento = departamento(2L, estabelecimento(11L), null);
        DepartamentoDTO dto = dto(null, 2L, null);

        when(mapper.toEntity(dto)).thenReturn(departamento);
        when(estabelecimentoRepository.findById(10L)).thenReturn(Optional.of(estabelecimento));
        when(departamentoRepository.findById(2L)).thenReturn(Optional.of(paiDeOutroEstabelecimento));

        assertThatThrownBy(() -> service.criar(dto))
                .isInstanceOf(HierarquiaDepartamentoInvalidaException.class)
                .hasMessageContaining("mesmo estabelecimento");

        verify(departamentoRepository, never()).save(departamento);
    }

    @Test
    void rejectsCycleWhenUpdatingDepartment() {
        Estabelecimento estabelecimento = estabelecimento(10L);
        Departamento existente = departamento(1L, estabelecimento, null);
        Departamento candidatoAPai = departamento(2L, estabelecimento, existente);
        DepartamentoDTO dto = dto(1L, 2L, null);

        when(departamentoRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(estabelecimentoRepository.findById(10L)).thenReturn(Optional.of(estabelecimento));
        when(departamentoRepository.findById(2L)).thenReturn(Optional.of(candidatoAPai));

        assertThatThrownBy(() -> service.atualizar(1L, dto))
                .isInstanceOf(HierarquiaDepartamentoInvalidaException.class)
                .hasMessageContaining("não pode ser pai");

        verify(departamentoRepository, never()).save(existente);
    }

    @Test
    void rejectsMovingDepartmentWhenItWouldLeaveChildrenInAnotherEstablishment() {
        Estabelecimento estabelecimentoAtual = estabelecimento(10L);
        Estabelecimento novoEstabelecimento = estabelecimento(11L);
        Departamento existente = departamento(1L, estabelecimentoAtual, null);
        DepartamentoDTO dto = new DepartamentoDTO(1L, "Financeiro", "FIN-001", 11L, null, null);

        when(departamentoRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(estabelecimentoRepository.findById(11L)).thenReturn(Optional.of(novoEstabelecimento));
        when(departamentoRepository.existsByDepartamentoPaiIdAndEstabelecimentoIdNot(1L, 11L)).thenReturn(true);

        assertThatThrownBy(() -> service.atualizar(1L, dto))
                .isInstanceOf(HierarquiaDepartamentoInvalidaException.class)
                .hasMessageContaining("possui filhos");

        assertThat(existente.getEstabelecimento()).isSameAs(estabelecimentoAtual);
        verify(departamentoRepository, never()).save(existente);
    }

    @Test
    void rejectsInactiveManager() {
        Departamento departamento = new Departamento();
        Estabelecimento estabelecimento = estabelecimento(10L);
        Colaborador gestorInativo = gestor(StatusColaborador.DESLIGADO);
        DepartamentoDTO dto = dto(null, null, 7L);

        when(mapper.toEntity(dto)).thenReturn(departamento);
        when(estabelecimentoRepository.findById(10L)).thenReturn(Optional.of(estabelecimento));
        when(colaboradorRepository.findById(7L)).thenReturn(Optional.of(gestorInativo));

        assertThatThrownBy(() -> service.criar(dto))
                .isInstanceOf(HierarquiaDepartamentoInvalidaException.class)
                .hasMessageContaining("colaborador ativo");

        verify(departamentoRepository, never()).save(departamento);
    }

    private DepartamentoDTO dto(Long id, Long departamentoPaiId, Long gestorResponsavelId) {
        return new DepartamentoDTO(id, "Financeiro", "FIN-001", 10L, departamentoPaiId, gestorResponsavelId);
    }

    private Estabelecimento estabelecimento(Long id) {
        Estabelecimento estabelecimento = new Estabelecimento();
        ReflectionTestUtils.setField(estabelecimento, "id", id);
        return estabelecimento;
    }

    private Departamento departamento(Long id, Estabelecimento estabelecimento, Departamento pai) {
        Departamento departamento = new Departamento();
        ReflectionTestUtils.setField(departamento, "id", id);
        departamento.setEstabelecimento(estabelecimento);
        departamento.setDepartamentoPai(pai);
        return departamento;
    }

    private Colaborador gestor(StatusColaborador status) {
        Colaborador gestor = mock(Colaborador.class);
        when(gestor.getStatus()).thenReturn(status);
        return gestor;
    }
}
