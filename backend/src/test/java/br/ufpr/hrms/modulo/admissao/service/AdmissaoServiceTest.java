package br.ufpr.hrms.modulo.admissao.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.ufpr.hrms.modulo.admissao.DTO.CriarAdmissaoRequest;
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
}
