package br.ufpr.hrms.modulo.admissao.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.ufpr.hrms.modulo.admissao.DTO.CriarAdmissaoRequest;
import br.ufpr.hrms.modulo.admissao.exception.AdmissaoNaoCancelavelException;
import br.ufpr.hrms.modulo.admissao.exception.CpfJaCadastradoException;
import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.model.EstadoCivil;
import br.ufpr.hrms.modulo.colaboradores.model.Sexo;
import br.ufpr.hrms.modulo.colaboradores.repository.ColaboradorRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;
import org.hibernate.exception.ConstraintViolationException;
import java.sql.SQLException;

@ExtendWith(MockitoExtension.class)
class AdmissaoServiceTest {

    @Mock
    private ColaboradorRepository colaboradorRepository;

    @InjectMocks
    private AdmissaoService admissaoService;

    @Test
    void rejectsCpfAlreadyRegisteredBeforePersisting() {
        CriarAdmissaoRequest request = requestWithCpf("111.444.777-35");
        when(colaboradorRepository.existsByCpf("11144477735")).thenReturn(true);

        assertThatThrownBy(() -> admissaoService.iniciar(request))
                .isInstanceOf(CpfJaCadastradoException.class)
                .hasMessage("Este CPF já está cadastrado no sistema.");

        verify(colaboradorRepository, never()).saveAndFlush(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void checksCpfAvailabilityUsingNormalizedDigits() {
        when(colaboradorRepository.existsByCpf("11144477735")).thenReturn(false);

        boolean disponivel = admissaoService.verificarDisponibilidadeCpf("111.444.777-35").disponivel();

        assertThat(disponivel).isTrue();
        verify(colaboradorRepository).existsByCpf("11144477735");
    }

    @Test
    void normalizesCpfAndCepBeforePersisting() {
        CriarAdmissaoRequest request = requestWithCpf("111.444.777-35");
        when(colaboradorRepository.existsByCpf("11144477735")).thenReturn(false);
        when(colaboradorRepository.saveAndFlush(org.mockito.ArgumentMatchers.any(Colaborador.class)))
                .thenAnswer(invocation -> {
                    Colaborador colaborador = invocation.getArgument(0);
                    ReflectionTestUtils.setField(colaborador, "id", 7L);
                    return colaborador;
                });

        var response = admissaoService.iniciar(request);

        ArgumentCaptor<Colaborador> captor = ArgumentCaptor.forClass(Colaborador.class);
        verify(colaboradorRepository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getCpf()).isEqualTo("11144477735");
        assertThat(captor.getValue().getCep()).isEqualTo("01001000");
        assertThat(response.id()).isEqualTo(7L);
    }

    @Test
    void doesNotTurnAnUnidentifiedIntegrityFailureIntoCpfConflict() {
        when(colaboradorRepository.existsByCpf("11144477735")).thenReturn(false);
        when(colaboradorRepository.saveAndFlush(org.mockito.ArgumentMatchers.any(Colaborador.class)))
                .thenThrow(new DataIntegrityViolationException("integrity failure"));

        assertThatThrownBy(() -> admissaoService.iniciar(requestWithCpf("111.444.777-35")))
                .isInstanceOf(DataIntegrityViolationException.class)
                .isNotInstanceOf(CpfJaCadastradoException.class);
    }

    @Test
    void turnsOnlyTheNamedCpfUniqueConstraintRaceIntoConflict() {
        when(colaboradorRepository.existsByCpf("11144477735")).thenReturn(false);
        when(colaboradorRepository.saveAndFlush(org.mockito.ArgumentMatchers.any(Colaborador.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "integrity failure",
                        new ConstraintViolationException(
                                "duplicate CPF",
                                new SQLException("duplicate"),
                                "uk_colaboradores_cpf"
                        )
                ));

        assertThatThrownBy(() -> admissaoService.iniciar(requestWithCpf("111.444.777-35")))
                .isInstanceOf(CpfJaCadastradoException.class);
    }

    @Test
    void cancelsAnAdmissionInProgressWithoutDeletingTheCollaborator() {
        Colaborador colaborador = colaboradorEmAndamento(7L);
        when(colaboradorRepository.findById(7L)).thenReturn(java.util.Optional.of(colaborador));
        when(colaboradorRepository.save(colaborador)).thenReturn(colaborador);

        var response = admissaoService.cancelar(7L);

        assertThat(response.id()).isEqualTo(7L);
        assertThat(response.status()).isEqualTo(br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador.CANCELADA);
        verify(colaboradorRepository).save(colaborador);
        verify(colaboradorRepository, never()).delete(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void treatsTheCancellationOfAnAlreadyCancelledAdmissionAsIdempotent() {
        Colaborador colaborador = colaboradorEmAndamento(7L);
        ReflectionTestUtils.setField(
                colaborador,
                "status",
                br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador.CANCELADA
        );
        when(colaboradorRepository.findById(7L)).thenReturn(java.util.Optional.of(colaborador));

        var response = admissaoService.cancelar(7L);

        assertThat(response.status()).isEqualTo(br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador.CANCELADA);
        verify(colaboradorRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void refusesToCancelAnActiveCollaborator() {
        Colaborador colaborador = colaboradorEmAndamento(7L);
        ReflectionTestUtils.setField(
                colaborador,
                "status",
                br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador.ATIVO
        );
        when(colaboradorRepository.findById(7L)).thenReturn(java.util.Optional.of(colaborador));

        assertThatThrownBy(() -> admissaoService.cancelar(7L))
                .isInstanceOf(AdmissaoNaoCancelavelException.class);

        verify(colaboradorRepository, never()).save(org.mockito.ArgumentMatchers.any());
        verify(colaboradorRepository, never()).delete(org.mockito.ArgumentMatchers.any());
    }

    private CriarAdmissaoRequest requestWithCpf(String cpf) {
        return new CriarAdmissaoRequest(
                "Maria de Souza",
                cpf,
                java.time.LocalDate.of(1995, 6, 15),
                Sexo.FEMININO,
                EstadoCivil.SOLTEIRO,
                "01001-000",
                "Praça da Sé",
                "100",
                null,
                "Sé",
                "São Paulo",
                "SP"
        );
    }

    private Colaborador colaboradorEmAndamento(Long id) {
        Colaborador colaborador = new Colaborador(
                "Maria de Souza",
                "11144477735",
                java.time.LocalDate.of(1995, 6, 15),
                Sexo.FEMININO,
                EstadoCivil.SOLTEIRO,
                "01001000",
                "Praça da Sé",
                "100",
                null,
                "Sé",
                "São Paulo",
                "SP"
        );
        ReflectionTestUtils.setField(colaborador, "id", id);
        return colaborador;
    }
}
