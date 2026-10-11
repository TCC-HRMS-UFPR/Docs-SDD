package br.ufpr.hrms.modulo.admissao.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.ufpr.hrms.modulo.admissao.DTO.CriarAdmissaoRequest;
import br.ufpr.hrms.modulo.admissao.DTO.AtualizarContratoAdmissaoRequest;
import br.ufpr.hrms.modulo.admissao.DTO.AtualizarDadosPessoaisAdmissaoRequest;
import br.ufpr.hrms.modulo.auditoria.service.AuditoriaService;
import br.ufpr.hrms.modulo.admissao.identidade.IdentidadeProvisionada;
import br.ufpr.hrms.modulo.admissao.identidade.IdentityProvisioningService;
import br.ufpr.hrms.modulo.admissao.notificacao.NotificacaoPrimeiroAcesso;
import br.ufpr.hrms.modulo.admissao.notificacao.EntregaPrimeiroAcessoException;
import br.ufpr.hrms.modulo.admissao.DTO.AtualizarDependentesAdmissaoRequest;
import br.ufpr.hrms.modulo.admissao.DTO.DependenteAdmissaoRequest;
import br.ufpr.hrms.modulo.admissao.exception.AdmissaoNaoCancelavelException;
import br.ufpr.hrms.modulo.admissao.exception.AdmissaoNaoEditavelException;
import br.ufpr.hrms.modulo.admissao.exception.AdmissaoNaoEfetivavelException;
import br.ufpr.hrms.modulo.admissao.exception.ContratoAdmissaoInvalidoException;
import br.ufpr.hrms.modulo.admissao.exception.CpfJaCadastradoException;
import br.ufpr.hrms.modulo.admissao.exception.DependentesDuplicadosException;
import br.ufpr.hrms.modulo.admissao.exception.EmailPessoalJaCadastradoException;
import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.model.Cargo;
import br.ufpr.hrms.modulo.colaboradores.model.ContratoTrabalho;
import br.ufpr.hrms.modulo.colaboradores.model.Departamento;
import br.ufpr.hrms.modulo.colaboradores.model.Dependente;
import br.ufpr.hrms.modulo.colaboradores.model.EstadoCivil;
import br.ufpr.hrms.modulo.colaboradores.model.GrauParentesco;
import br.ufpr.hrms.modulo.colaboradores.model.Sexo;
import br.ufpr.hrms.modulo.colaboradores.model.JornadaTrabalho;
import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;
import br.ufpr.hrms.modulo.colaboradores.model.StatusContrato;
import br.ufpr.hrms.modulo.colaboradores.model.TipoContrato;
import br.ufpr.hrms.modulo.colaboradores.model.StatusDependente;
import br.ufpr.hrms.modulo.colaboradores.repository.ColaboradorRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.ContratoTrabalhoRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.CargoRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.DepartamentoRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.DependenteRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.JornadaTrabalhoRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.AlteracaoContratualRepository;
import br.ufpr.hrms.modulo.folha_de_pagamento.repository.ContratoRubricaRepository;
import br.ufpr.hrms.modulo.folha_de_pagamento.repository.RubricaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;
import org.hibernate.exception.ConstraintViolationException;
import java.sql.SQLException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionSynchronization;

@ExtendWith(MockitoExtension.class)
class AdmissaoServiceTest {

    @Mock
    private ColaboradorRepository colaboradorRepository;

    @Mock
    private DependenteRepository dependenteRepository;

    @Mock
    private ContratoTrabalhoRepository contratoTrabalhoRepository;

    @Mock
    private CargoRepository cargoRepository;

    @Mock
    private DepartamentoRepository departamentoRepository;

    @Mock
    private JornadaTrabalhoRepository jornadaTrabalhoRepository;

    @Mock
    private RubricaRepository rubricaRepository;

    @Mock
    private ContratoRubricaRepository contratoRubricaRepository;

    @Mock
    private AlteracaoContratualRepository alteracaoContratualRepository;

    @Mock
    private IdentityProvisioningService identityProvisioningService;

    @Mock
    private NotificacaoPrimeiroAcesso notificacaoPrimeiroAcesso;

    @Mock
    private AuditoriaService auditoriaService;

    @InjectMocks
    private AdmissaoService admissaoService;

    @BeforeEach
    void iniciarSincronizacaoTransacional() {
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void limparSincronizacaoTransacional() {
        TransactionSynchronizationManager.clearSynchronization();
    }

    @Test
    void rejectsCpfAlreadyRegisteredBeforePersisting() {
        CriarAdmissaoRequest request = requestWithCpf("111.444.777-35");
        Colaborador colaborador = colaboradorEmAndamento(7L);
        ReflectionTestUtils.setField(colaborador, "status", br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador.ATIVO);
        when(colaboradorRepository.findByCpf("11144477735")).thenReturn(java.util.Optional.of(colaborador));

        assertThatThrownBy(() -> admissaoService.iniciar(request))
                .isInstanceOf(CpfJaCadastradoException.class)
                .hasMessage("Este CPF já está cadastrado no sistema.");

        verify(colaboradorRepository, never()).saveAndFlush(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void checksCpfAvailabilityUsingNormalizedDigits() {
        when(colaboradorRepository.existsByCpfAndStatusNot(
                "11144477735",
                br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador.CANCELADA
        )).thenReturn(false);

        boolean disponivel = admissaoService.verificarDisponibilidadeCpf("111.444.777-35").disponivel();

        assertThat(disponivel).isTrue();
        verify(colaboradorRepository).existsByCpfAndStatusNot(
                "11144477735",
                br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador.CANCELADA
        );
    }

    @Test
    void normalizesCpfAndCepBeforePersisting() {
        CriarAdmissaoRequest request = requestWithCpf("111.444.777-35");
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
    void rejectsAnAlreadyRegisteredPersonalEmailBeforePersisting() {
        when(colaboradorRepository.existsByEmailPessoalAndIdNot("maria.souza@example.com", null)).thenReturn(true);

        assertThatThrownBy(() -> admissaoService.iniciar(requestWithCpf("111.444.777-35")))
                .isInstanceOf(EmailPessoalJaCadastradoException.class);

        verify(colaboradorRepository, never()).saveAndFlush(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void doesNotTurnAnUnidentifiedIntegrityFailureIntoCpfConflict() {
        when(colaboradorRepository.saveAndFlush(org.mockito.ArgumentMatchers.any(Colaborador.class)))
                .thenThrow(new DataIntegrityViolationException("integrity failure"));

        assertThatThrownBy(() -> admissaoService.iniciar(requestWithCpf("111.444.777-35")))
                .isInstanceOf(DataIntegrityViolationException.class)
                .isNotInstanceOf(CpfJaCadastradoException.class);
    }

    @Test
    void turnsOnlyTheNamedCpfUniqueConstraintRaceIntoConflict() {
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
        when(colaboradorRepository.findByIdForUpdate(7L)).thenReturn(java.util.Optional.of(colaborador));
        when(colaboradorRepository.save(colaborador)).thenReturn(colaborador);

        var response = admissaoService.cancelar(7L);

        assertThat(response.id()).isEqualTo(7L);
        assertThat(response.status()).isEqualTo(br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador.CANCELADA);
        verify(colaboradorRepository).save(colaborador);
        verify(colaboradorRepository, never()).delete(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void restartsCancelledAdmissionWithTheSameCpfAndInactivatesItsOldDependents() {
        Colaborador colaborador = colaboradorEmAndamento(7L);
        Dependente dependente = dependente(colaborador, "39053344705");
        ReflectionTestUtils.setField(
                colaborador,
                "status",
                br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador.CANCELADA
        );
        when(colaboradorRepository.findByCpf("11144477735")).thenReturn(java.util.Optional.of(colaborador));
        when(dependenteRepository.findByColaboradorId(7L)).thenReturn(List.of(dependente));
        when(colaboradorRepository.saveAndFlush(colaborador)).thenReturn(colaborador);

        var response = admissaoService.iniciar(requestWithCpf("111.444.777-35"));

        assertThat(response.id()).isEqualTo(7L);
        assertThat(response.status()).isEqualTo(br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador.ADMISSAO_EM_ANDAMENTO);
        assertThat(dependente.getStatus()).isEqualTo(StatusDependente.INATIVO);
        verify(dependenteRepository).save(dependente);
        verify(colaboradorRepository).saveAndFlush(colaborador);
    }

    @Test
    void treatsTheCancellationOfAnAlreadyCancelledAdmissionAsIdempotent() {
        Colaborador colaborador = colaboradorEmAndamento(7L);
        ReflectionTestUtils.setField(
                colaborador,
                "status",
                br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador.CANCELADA
        );
        when(colaboradorRepository.findByIdForUpdate(7L)).thenReturn(java.util.Optional.of(colaborador));

        var response = admissaoService.cancelar(7L);

        assertThat(response.status()).isEqualTo(br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador.CANCELADA);
        verify(colaboradorRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void updatesPersonalDataOnlyWhileTheAdmissionIsInProgressAndKeepsTheCpf() {
        Colaborador colaborador = colaboradorEmAndamento(7L);
        when(colaboradorRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(colaborador));
        when(colaboradorRepository.save(colaborador)).thenReturn(colaborador);
        when(contratoTrabalhoRepository.findFirstByColaboradorIdAndStatusOrderByIdDesc(7L, StatusContrato.EM_ADMISSAO))
                .thenReturn(Optional.empty());
        when(contratoTrabalhoRepository.findFirstByColaboradorIdAndStatusOrderByIdDesc(7L, StatusContrato.ATIVO))
                .thenReturn(Optional.empty());
        when(dependenteRepository.findByColaboradorId(7L)).thenReturn(List.of());

        var response = admissaoService.atualizarDadosPessoais(7L, new AtualizarDadosPessoaisAdmissaoRequest(
                "Maria da Silva",
                LocalDate.of(1995, 6, 15),
                Sexo.FEMININO,
                EstadoCivil.CASADO,
                "80010-000",
                "Rua das Flores",
                "55",
                "Apto 10",
                "Centro",
                "Curitiba",
                "pr",
                null,
                "maria.souza@example.com",
                null
        ));

        assertThat(response.nomeCompleto()).isEqualTo("Maria da Silva");
        assertThat(response.cpf()).isEqualTo("11144477735");
        assertThat(response.cep()).isEqualTo("80010000");
        assertThat(response.uf()).isEqualTo("PR");
        verify(auditoriaService).registrar("DADOS_PESSOAIS_ADMISSAO_ATUALIZADOS", "COLABORADOR", 7L);
    }

    @Test
    void refusesToCancelAnActiveCollaborator() {
        Colaborador colaborador = colaboradorEmAndamento(7L);
        ReflectionTestUtils.setField(
                colaborador,
                "status",
                br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador.ATIVO
        );
        when(colaboradorRepository.findByIdForUpdate(7L)).thenReturn(java.util.Optional.of(colaborador));

        assertThatThrownBy(() -> admissaoService.cancelar(7L))
                .isInstanceOf(AdmissaoNaoCancelavelException.class);

        verify(colaboradorRepository, never()).save(org.mockito.ArgumentMatchers.any());
        verify(colaboradorRepository, never()).delete(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void persistsAndNormalizesTheDependentListOfAnAdmissionInProgress() {
        Colaborador colaborador = colaboradorEmAndamento(7L);
        when(colaboradorRepository.findByIdForUpdate(7L)).thenReturn(java.util.Optional.of(colaborador));
        when(dependenteRepository.findByColaboradorId(7L)).thenReturn(List.of());
        when(dependenteRepository.save(org.mockito.ArgumentMatchers.any(Dependente.class)))
                .thenAnswer(invocation -> {
                    Dependente dependente = invocation.getArgument(0);
                    ReflectionTestUtils.setField(dependente, "id", 9L);
                    return dependente;
                });

        var response = admissaoService.atualizarDependentes(7L, new AtualizarDependentesAdmissaoRequest(List.of(
                dependenteRequest("390.533.447-05")
        )));

        assertThat(response.admissaoId()).isEqualTo(7L);
        assertThat(response.dependentes()).singleElement().satisfies(dependente -> {
            assertThat(dependente.id()).isEqualTo(9L);
            assertThat(dependente.cpf()).isEqualTo("39053344705");
        });
        ArgumentCaptor<Dependente> captor = ArgumentCaptor.forClass(Dependente.class);
        verify(dependenteRepository).save(captor.capture());
        verify(colaboradorRepository).findByIdForUpdate(7L);
        assertThat(captor.getValue().getStatus()).isEqualTo(StatusDependente.ATIVO);
        assertThat(captor.getValue().getColaborador()).isSameAs(colaborador);
    }

    @Test
    void inactivatesMissingDependentsInsteadOfDeletingTheirHistory() {
        Colaborador colaborador = colaboradorEmAndamento(7L);
        Dependente existente = dependente(colaborador, "39053344705");
        when(colaboradorRepository.findByIdForUpdate(7L)).thenReturn(java.util.Optional.of(colaborador));
        when(dependenteRepository.findByColaboradorId(7L)).thenReturn(List.of(existente));
        when(dependenteRepository.save(existente)).thenReturn(existente);

        var response = admissaoService.atualizarDependentes(
                7L,
                new AtualizarDependentesAdmissaoRequest(List.of())
        );

        assertThat(response.dependentes()).isEmpty();
        assertThat(existente.getStatus()).isEqualTo(StatusDependente.INATIVO);
        verify(dependenteRepository).save(existente);
        verify(dependenteRepository, never()).delete(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsDuplicateDependentCpfInTheSameRequest() {
        Colaborador colaborador = colaboradorEmAndamento(7L);
        when(colaboradorRepository.findByIdForUpdate(7L)).thenReturn(java.util.Optional.of(colaborador));

        assertThatThrownBy(() -> admissaoService.atualizarDependentes(
                7L,
                new AtualizarDependentesAdmissaoRequest(List.of(
                        dependenteRequest("39053344705"),
                        dependenteRequest("390.533.447-05")
                ))
        )).isInstanceOf(DependentesDuplicadosException.class);

        verify(dependenteRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void refusesToChangeACompletedOrCancelledAdmission() {
        Colaborador colaborador = colaboradorEmAndamento(7L);
        ReflectionTestUtils.setField(colaborador, "status", br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador.CANCELADA);
        when(colaboradorRepository.findByIdForUpdate(7L)).thenReturn(java.util.Optional.of(colaborador));

        assertThatThrownBy(() -> admissaoService.atualizarDependentes(
                7L,
                new AtualizarDependentesAdmissaoRequest(List.of())
        )).isInstanceOf(AdmissaoNaoEditavelException.class);

        verify(dependenteRepository, never()).findByColaboradorId(org.mockito.ArgumentMatchers.anyLong());
    }

    @Test
    void savesOnlyOneDraftContractAndValidatesTheSalaryAgainstTheActiveCargo() {
        Colaborador colaborador = colaboradorEmAndamento(7L);
        Cargo cargo = cargo(8L, true);
        Departamento departamento = departamento(9L);
        JornadaTrabalho jornada = jornada(10L, true);
        when(colaboradorRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(colaborador));
        when(cargoRepository.findById(8L)).thenReturn(Optional.of(cargo));
        when(departamentoRepository.findById(9L)).thenReturn(Optional.of(departamento));
        when(jornadaTrabalhoRepository.findById(10L)).thenReturn(Optional.of(jornada));
        when(contratoTrabalhoRepository.findFirstByColaboradorIdAndStatusOrderByIdDesc(7L, StatusContrato.EM_ADMISSAO))
                .thenReturn(Optional.empty());
        when(contratoTrabalhoRepository.saveAndFlush(org.mockito.ArgumentMatchers.any(ContratoTrabalho.class)))
                .thenAnswer(invocation -> {
                    ContratoTrabalho contrato = invocation.getArgument(0);
                    ReflectionTestUtils.setField(contrato, "id", 12L);
                    return contrato;
                });
        when(rubricaRepository.findAllById(org.mockito.ArgumentMatchers.any())).thenReturn(List.of());
        when(contratoRubricaRepository.findAllByContratoId(12L)).thenReturn(List.of());

        var response = admissaoService.atualizarContrato(7L, contratoRequest());

        assertThat(response.id()).isEqualTo(12L);
        assertThat(response.status()).isEqualTo(StatusContrato.EM_ADMISSAO);
        assertThat(response.matricula()).isNull();
        verify(contratoRubricaRepository).deleteByContratoId(12L);
    }

    @Test
    void rejectsTheContractWhenTheSelectedCargoIsInactive() {
        Colaborador colaborador = colaboradorEmAndamento(7L);
        when(colaboradorRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(colaborador));
        when(cargoRepository.findById(8L)).thenReturn(Optional.of(cargo(8L, false)));

        assertThatThrownBy(() -> admissaoService.atualizarContrato(7L, contratoRequest()))
                .isInstanceOf(ContratoAdmissaoInvalidoException.class)
                .hasMessage("O cargo informado está inativo.");

        verify(contratoTrabalhoRepository, never()).saveAndFlush(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsAdmissionOnOrBeforeBirthWithoutPersistingAContract() {
        Colaborador colaborador = colaboradorEmAndamento(7L);
        when(colaboradorRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(colaborador));
        when(cargoRepository.findById(8L)).thenReturn(Optional.of(cargo(8L, true)));
        when(departamentoRepository.findById(9L)).thenReturn(Optional.of(departamento(9L)));
        when(jornadaTrabalhoRepository.findById(10L)).thenReturn(Optional.of(jornada(10L, true)));
        var request = new AtualizarContratoAdmissaoRequest(8L, 9L, 10L,
                TipoContrato.CLT_PRAZO_INDETERMINADO, colaborador.getDataNascimento(), null,
                new BigDecimal("3500.00"), false, List.of());

        assertThatThrownBy(() -> admissaoService.atualizarContrato(7L, request))
                .isInstanceOf(ContratoAdmissaoInvalidoException.class)
                .hasMessage("A data de admissão deve ser posterior à data de nascimento.");
        verify(contratoTrabalhoRepository, never()).saveAndFlush(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsBirthCorrectionThatWouldInvalidateTheDraftContract() {
        Colaborador colaborador = colaboradorEmAndamento(7L);
        when(colaboradorRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(colaborador));
        when(contratoTrabalhoRepository.findFirstByColaboradorIdAndStatusOrderByIdDesc(7L, StatusContrato.EM_ADMISSAO))
                .thenReturn(Optional.of(contratoEmAdmissao(12L, colaborador)));
        var request = new AtualizarDadosPessoaisAdmissaoRequest("Pessoa de teste",
                LocalDate.of(2026, 10, 1), Sexo.FEMININO, EstadoCivil.SOLTEIRO,
                "01001-000", "Rua de teste", "1", null, "Bairro", "Cidade", "SP",
                null, "pessoa@example.test", null);

        assertThatThrownBy(() -> admissaoService.atualizarDadosPessoais(7L, request))
                .isInstanceOf(ContratoAdmissaoInvalidoException.class);
        assertThat(colaborador.getDataNascimento()).isEqualTo(LocalDate.of(1995, 6, 15));
        verify(colaboradorRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void efetivaTheDraftOnceGeneratesTheMatriculaProvisionsTheIdentityAndSendsInstructions() {
        Colaborador colaborador = colaboradorEmAndamento(7L);
        ContratoTrabalho contrato = contratoEmAdmissao(12L, colaborador);
        when(colaboradorRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(colaborador));
        when(contratoTrabalhoRepository.findFirstByColaboradorIdAndStatusOrderByIdDesc(7L, StatusContrato.EM_ADMISSAO))
                .thenReturn(Optional.of(contrato));
        when(identityProvisioningService.provisionarFuncionario(
                7L,
                "Maria de Souza",
                "maria.souza@example.com"
        )).thenReturn(new IdentidadeProvisionada("keycloak-user-id", "SenhaTemporaria!2"));
        when(contratoTrabalhoRepository.saveAndFlush(contrato)).thenReturn(contrato);

        var response = admissaoService.efetivar(7L);

        assertThat(response.status()).isEqualTo(StatusColaborador.ATIVO);
        assertThat(response.matricula()).isEqualTo("MAT-00000012");
        assertThat(contrato.getStatus()).isEqualTo(StatusContrato.ATIVO);
        verify(notificacaoPrimeiroAcesso).enviar(
                "Maria de Souza",
                "maria.souza@example.com",
                "SenhaTemporaria!2"
        );
        verify(alteracaoContratualRepository).save(org.mockito.ArgumentMatchers.any());
        verify(auditoriaService).registrar("ADMISSAO_EFETIVADA", "COLABORADOR", 7L);
    }

    @Test
    void returnsTheCompletedAdmissionWithoutProvisioningOrSendingInstructionsAgain() {
        Colaborador colaborador = colaboradorEmAndamento(7L);
        colaborador.efetivar();
        ContratoTrabalho contrato = contratoEmAdmissao(12L, colaborador);
        contrato.efetivar("MAT-00000012");
        when(colaboradorRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(colaborador));
        when(contratoTrabalhoRepository.findFirstByColaboradorIdAndStatusOrderByIdDesc(7L, StatusContrato.ATIVO))
                .thenReturn(Optional.of(contrato));

        var response = admissaoService.efetivar(7L);

        assertThat(response.matricula()).isEqualTo("MAT-00000012");
        verify(identityProvisioningService, never()).provisionarFuncionario(
                org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString()
        );
        verify(notificacaoPrimeiroAcesso, never()).enviar(
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString()
        );
    }

    @Test
    void removesTheProvisionedIdentityWhenTheFirstAccessEmailCannotBeDelivered() {
        Colaborador colaborador = colaboradorEmAndamento(7L);
        ContratoTrabalho contrato = contratoEmAdmissao(12L, colaborador);
        when(colaboradorRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(colaborador));
        when(contratoTrabalhoRepository.findFirstByColaboradorIdAndStatusOrderByIdDesc(7L, StatusContrato.EM_ADMISSAO))
                .thenReturn(Optional.of(contrato));
        when(identityProvisioningService.provisionarFuncionario(
                7L,
                "Maria de Souza",
                "maria.souza@example.com"
        )).thenReturn(new IdentidadeProvisionada("keycloak-user-id", "SenhaTemporaria!2"));
        org.mockito.Mockito.doThrow(new EntregaPrimeiroAcessoException("provedor indisponível"))
                .when(notificacaoPrimeiroAcesso)
                .enviar(
                        "Maria de Souza",
                        "maria.souza@example.com",
                        "SenhaTemporaria!2"
                );

        assertThatThrownBy(() -> admissaoService.efetivar(7L))
                .isInstanceOf(EntregaPrimeiroAcessoException.class);

        TransactionSynchronizationManager.getSynchronizations().forEach(sincronizacao ->
                sincronizacao.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK)
        );

        assertThat(colaborador.getStatus()).isEqualTo(StatusColaborador.ADMISSAO_EM_ANDAMENTO);
        assertThat(contrato.getStatus()).isEqualTo(StatusContrato.EM_ADMISSAO);
        verify(identityProvisioningService).remover("keycloak-user-id");
        verify(contratoTrabalhoRepository, never()).saveAndFlush(contrato);
    }

    @Test
    void refusesToFinalizeWithoutDraftContract() {
        Colaborador colaborador = colaboradorEmAndamento(7L);
        when(colaboradorRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(colaborador));
        when(contratoTrabalhoRepository.findFirstByColaboradorIdAndStatusOrderByIdDesc(7L, StatusContrato.EM_ADMISSAO))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> admissaoService.efetivar(7L))
                .isInstanceOf(AdmissaoNaoEfetivavelException.class)
                .hasMessage("Informe os dados contratuais antes de efetivar a admissão.");

        verify(identityProvisioningService, never()).provisionarFuncionario(
                org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString()
        );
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
                "SP",
                null,
                "maria.souza@example.com",
                null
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
                "SP",
                null,
                "maria.souza@example.com",
                null
        );
        ReflectionTestUtils.setField(colaborador, "id", id);
        return colaborador;
    }

    private DependenteAdmissaoRequest dependenteRequest(String cpf) {
        return new DependenteAdmissaoRequest(
                "Ana de Souza",
                cpf,
                LocalDate.of(2018, 4, 10),
                GrauParentesco.FILHO_A,
                true,
                true
        );
    }

    private Dependente dependente(Colaborador colaborador, String cpf) {
        Dependente dependente = new Dependente();
        dependente.setNomeCompleto("Ana de Souza");
        dependente.setCpf(cpf);
        dependente.setDataNascimento(LocalDate.of(2018, 4, 10));
        dependente.setGrauParentesco(GrauParentesco.FILHO_A);
        dependente.setIncideIrrf(true);
        dependente.setElegivelSalarioFamilia(true);
        dependente.setStatus(StatusDependente.ATIVO);
        dependente.setColaborador(colaborador);
        return dependente;
    }

    private AtualizarContratoAdmissaoRequest contratoRequest() {
        return new AtualizarContratoAdmissaoRequest(
                8L,
                9L,
                10L,
                TipoContrato.CLT_PRAZO_INDETERMINADO,
                LocalDate.of(2026, 10, 1),
                null,
                new BigDecimal("3500.00"),
                false,
                List.of()
        );
    }

    private Cargo cargo(Long id, boolean ativo) {
        Cargo cargo = new Cargo();
        ReflectionTestUtils.setField(cargo, "id", id);
        cargo.setTitulo("Analista de RH");
        cargo.setPisoSalarial(new BigDecimal("3000.00"));
        cargo.setTetoSalarial(new BigDecimal("5000.00"));
        cargo.setAtivo(ativo);
        return cargo;
    }

    private Departamento departamento(Long id) {
        Departamento departamento = new Departamento();
        ReflectionTestUtils.setField(departamento, "id", id);
        return departamento;
    }

    private JornadaTrabalho jornada(Long id, boolean ativo) {
        JornadaTrabalho jornada = new JornadaTrabalho();
        ReflectionTestUtils.setField(jornada, "id", id);
        jornada.setAtivo(ativo);
        return jornada;
    }

    private ContratoTrabalho contratoEmAdmissao(Long id, Colaborador colaborador) {
        ContratoTrabalho contrato = new ContratoTrabalho();
        ReflectionTestUtils.setField(contrato, "id", id);
        contrato.salvarComoRascunho(
                TipoContrato.CLT_PRAZO_INDETERMINADO,
                LocalDate.of(2026, 10, 1),
                null,
                new BigDecimal("3500.00"),
                false,
                colaborador,
                cargo(8L, true),
                departamento(9L),
                jornada(10L, true)
        );
        return contrato;
    }
}
