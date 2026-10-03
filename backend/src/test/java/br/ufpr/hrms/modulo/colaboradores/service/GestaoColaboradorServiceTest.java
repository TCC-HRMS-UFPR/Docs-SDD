package br.ufpr.hrms.modulo.colaboradores.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.ufpr.hrms.modulo.admissao.identidade.IdentityProvisioningService;
import br.ufpr.hrms.modulo.auditoria.service.AuditoriaService;
import br.ufpr.hrms.modulo.colaboradores.DTO.AtualizarContratoColaboradorRequest;
import br.ufpr.hrms.modulo.colaboradores.DTO.AtualizarDadosPessoaisColaboradorRequest;
import br.ufpr.hrms.modulo.colaboradores.model.AlteracaoContratual;
import br.ufpr.hrms.modulo.colaboradores.model.Cargo;
import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.model.ContratoTrabalho;
import br.ufpr.hrms.modulo.colaboradores.model.Departamento;
import br.ufpr.hrms.modulo.colaboradores.model.EstadoCivil;
import br.ufpr.hrms.modulo.colaboradores.model.JornadaTrabalho;
import br.ufpr.hrms.modulo.colaboradores.model.MotivoAlteracaoContratual;
import br.ufpr.hrms.modulo.colaboradores.model.Sexo;
import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;
import br.ufpr.hrms.modulo.colaboradores.model.StatusContrato;
import br.ufpr.hrms.modulo.colaboradores.model.TipoContrato;
import br.ufpr.hrms.modulo.colaboradores.repository.AlteracaoContratualRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.CargoRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.ColaboradorRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.ContratoTrabalhoRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.DepartamentoRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.HistoricoCadastralColaboradorRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.JornadaTrabalhoRepository;
import br.ufpr.hrms.modulo.folha_de_pagamento.repository.ContratoRubricaRepository;
import br.ufpr.hrms.modulo.folha_de_pagamento.repository.RubricaRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@ExtendWith(MockitoExtension.class)
class GestaoColaboradorServiceTest {

    @Mock private ColaboradorRepository colaboradorRepository;
    @Mock private ContratoTrabalhoRepository contratoTrabalhoRepository;
    @Mock private CargoRepository cargoRepository;
    @Mock private DepartamentoRepository departamentoRepository;
    @Mock private JornadaTrabalhoRepository jornadaTrabalhoRepository;
    @Mock private RubricaRepository rubricaRepository;
    @Mock private ContratoRubricaRepository contratoRubricaRepository;
    @Mock private AlteracaoContratualRepository alteracaoContratualRepository;
    @Mock private HistoricoCadastralColaboradorRepository historicoCadastralRepository;
    @Mock private IdentityProvisioningService identityProvisioningService;
    @Mock private AuditoriaService auditoriaService;
    @InjectMocks private GestaoColaboradorService gestaoColaboradorService;

    @BeforeEach
    void iniciarSincronizacaoTransacional() {
        TransactionSynchronizationManager.initSynchronization();
        autenticarComo("ROLE_GESTOR_RH");
    }

    @AfterEach
    void limparSincronizacaoTransacional() {
        TransactionSynchronizationManager.clearSynchronization();
        SecurityContextHolder.clearContext();
    }

    @Test
    void recordsBeforeAndAfterSnapshotAndSynchronizesIdentityWhenTheNameChanges() {
        Colaborador colaborador = colaboradorAtivo();
        ContratoTrabalho contrato = contratoAtivo(colaborador, cargo(8L, "Pessoa Desenvolvedora"));
        when(colaboradorRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(colaborador));
        when(contratoTrabalhoRepository.findFirstByColaboradorIdAndStatusOrderByIdDesc(7L, StatusContrato.ATIVO))
                .thenReturn(Optional.of(contrato));
        when(contratoRubricaRepository.findAllByContratoIdAndFimVigenciaIsNull(12L)).thenReturn(List.of());
        when(auditoriaService.identificadorAtorAtual()).thenReturn("gestor.rh");

        var response = gestaoColaboradorService.atualizarDadosPessoais(7L, new AtualizarDadosPessoaisColaboradorRequest(
                "Maria da Silva",
                Sexo.FEMININO,
                EstadoCivil.CASADO,
                "80010000",
                "Rua das Flores",
                "55",
                null,
                "Centro",
                "Curitiba",
                "PR"
        ));

        assertThat(response.nomeCompleto()).isEqualTo("Maria da Silva");
        verify(identityProvisioningService).atualizarNomeFuncionario(7L, "Maria da Silva");
        ArgumentCaptor<br.ufpr.hrms.modulo.colaboradores.model.HistoricoCadastralColaborador> captor =
                ArgumentCaptor.forClass(br.ufpr.hrms.modulo.colaboradores.model.HistoricoCadastralColaborador.class);
        verify(historicoCadastralRepository).save(captor.capture());
        assertThat(captor.getValue().getDadosAnteriores()).contains("Maria de Souza");
        assertThat(captor.getValue().getDadosNovos()).contains("Maria da Silva");
        assertThat(captor.getValue().getDadosAnteriores())
                .doesNotContain("11144477735")
                .doesNotContain("1995-06-15");
        verify(auditoriaService).registrar("DADOS_PESSOAIS_COLABORADOR_ATUALIZADOS", "COLABORADOR", 7L);
    }

    @Test
    void listsActiveCollaboratorsFromTheSingleSummaryQuery() {
        Colaborador colaborador = colaboradorAtivo();
        ContratoTrabalho contrato = contratoAtivo(colaborador, cargo(8L, "Pessoa Desenvolvedora"));
        when(contratoTrabalhoRepository.findAllAtivosComDadosParaResumo(
                StatusColaborador.ATIVO,
                StatusContrato.ATIVO
        )).thenReturn(List.of(contrato));

        var resposta = gestaoColaboradorService.listarAtivos("MAT-00000012");

        assertThat(resposta).singleElement().satisfies(item -> {
            assertThat(item.id()).isEqualTo(7L);
            assertThat(item.matricula()).isEqualTo("MAT-00000012");
            assertThat(item.cargo()).isEqualTo("Pessoa Desenvolvedora");
        });
        verifyNoInteractions(colaboradorRepository);
        verify(contratoTrabalhoRepository, org.mockito.Mockito.never())
                .findFirstByColaboradorIdAndStatusOrderByIdDesc(any(), any());
    }

    @Test
    void closesTheCurrentContractualValidityBeforePersistingANewSnapshot() {
        Colaborador colaborador = colaboradorAtivo();
        Cargo cargoAtual = cargo(8L, "Pessoa Desenvolvedora");
        Cargo cargoPromovido = cargo(9L, "Pessoa Desenvolvedora Sênior");
        ContratoTrabalho contrato = contratoAtivo(colaborador, cargoAtual);
        AlteracaoContratual vigenciaAtual = vigenciaAtual(contrato, cargoAtual);
        when(colaboradorRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(colaborador));
        when(contratoTrabalhoRepository.findFirstByColaboradorIdAndStatusOrderByIdDesc(7L, StatusContrato.ATIVO))
                .thenReturn(Optional.of(contrato));
        when(cargoRepository.findById(9L)).thenReturn(Optional.of(cargoPromovido));
        when(departamentoRepository.findById(4L)).thenReturn(Optional.of(contrato.getDepartamento()));
        when(jornadaTrabalhoRepository.findById(5L)).thenReturn(Optional.of(contrato.getJornadaTrabalho()));
        when(contratoRubricaRepository.findAllByContratoIdAndFimVigenciaIsNull(12L)).thenReturn(List.of());
        when(alteracaoContratualRepository.findFirstByContratoIdAndDataFimIsNullOrderByDataInicioDesc(12L))
                .thenReturn(Optional.of(vigenciaAtual));

        gestaoColaboradorService.atualizarContrato(7L, new AtualizarContratoColaboradorRequest(
                9L,
                4L,
                5L,
                TipoContrato.CLT_PRAZO_INDETERMINADO,
                null,
                new BigDecimal("5000.00"),
                false,
                List.of(),
                LocalDate.of(2026, 2, 1),
                MotivoAlteracaoContratual.PROMOCAO
        ));

        assertThat(vigenciaAtual.getDataFim()).isEqualTo(LocalDate.of(2026, 1, 31));
        ArgumentCaptor<AlteracaoContratual> captor = ArgumentCaptor.forClass(AlteracaoContratual.class);
        verify(alteracaoContratualRepository, org.mockito.Mockito.times(2)).save(captor.capture());
        AlteracaoContratual novaVigencia = captor.getAllValues().get(1);
        assertThat(novaVigencia.getDataInicio()).isEqualTo(LocalDate.of(2026, 2, 1));
        assertThat(novaVigencia.getCargo()).isSameAs(cargoPromovido);
        assertThat(novaVigencia.getMotivo()).isEqualTo(MotivoAlteracaoContratual.PROMOCAO);
        assertThat(novaVigencia.getRemuneracaoAtual()).isEqualByComparingTo("5000.00");
    }

    @Test
    void deniesPrivilegedContractualChangesForOperationalHr() {
        Colaborador colaborador = colaboradorAtivo();
        ContratoTrabalho contrato = contratoAtivo(colaborador, cargo(8L, "Pessoa Desenvolvedora"));
        when(colaboradorRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(colaborador));
        when(contratoTrabalhoRepository.findFirstByColaboradorIdAndStatusOrderByIdDesc(7L, StatusContrato.ATIVO))
                .thenReturn(Optional.of(contrato));
        autenticarComo("ROLE_FUNCIONARIO_RH");

        assertThatThrownBy(() -> gestaoColaboradorService.atualizarContrato(7L, new AtualizarContratoColaboradorRequest(
                8L,
                4L,
                5L,
                TipoContrato.CLT_PRAZO_INDETERMINADO,
                null,
                new BigDecimal("5000.00"),
                false,
                List.of(),
                LocalDate.of(2026, 2, 1),
                MotivoAlteracaoContratual.PROMOCAO
        )))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);

        verify(cargoRepository, org.mockito.Mockito.never()).findById(any());
    }

    private void autenticarComo(String autoridade) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "usuario.teste",
                null,
                List.of(new SimpleGrantedAuthority(autoridade))
        ));
    }

    private Colaborador colaboradorAtivo() {
        Colaborador colaborador = new Colaborador(
                "Maria de Souza", "11144477735", LocalDate.of(1995, 6, 15), Sexo.FEMININO,
                EstadoCivil.SOLTEIRO, "01001000", "Praça da Sé", "100", null, "Sé", "São Paulo", "SP"
        );
        ReflectionTestUtils.setField(colaborador, "id", 7L);
        colaborador.efetivar();
        return colaborador;
    }

    private ContratoTrabalho contratoAtivo(Colaborador colaborador, Cargo cargo) {
        Departamento departamento = new Departamento();
        ReflectionTestUtils.setField(departamento, "id", 4L);
        departamento.setNomeDepartamento("Tecnologia");
        departamento.setCentroCusto("TI");
        JornadaTrabalho jornada = new JornadaTrabalho();
        ReflectionTestUtils.setField(jornada, "id", 5L);
        jornada.setDescricao("220 horas");
        jornada.setHorasSemanais(44);
        jornada.setHorasMensais(220);
        jornada.setAtivo(true);
        ContratoTrabalho contrato = new ContratoTrabalho();
        contrato.salvarComoRascunho(
                TipoContrato.CLT_PRAZO_INDETERMINADO, LocalDate.of(2026, 1, 5), null,
                new BigDecimal("3500.00"), false, colaborador, cargo, departamento, jornada
        );
        ReflectionTestUtils.setField(contrato, "id", 12L);
        contrato.efetivar("MAT-00000012");
        return contrato;
    }

    private AlteracaoContratual vigenciaAtual(ContratoTrabalho contrato, Cargo cargo) {
        AlteracaoContratual vigencia = new AlteracaoContratual();
        vigencia.setContrato(contrato);
        vigencia.setDataInicio(LocalDate.of(2026, 1, 5));
        vigencia.setCargo(cargo);
        vigencia.setDepartamento(contrato.getDepartamento());
        vigencia.setJornadaTrabalho(contrato.getJornadaTrabalho());
        vigencia.setTipoContrato(contrato.getTipoContrato());
        vigencia.setRemuneracaoAtual(contrato.getRemuneracaoAtual());
        vigencia.setClausulaAssecuratoria(false);
        vigencia.setMotivo(MotivoAlteracaoContratual.ADMISSAO);
        return vigencia;
    }

    private Cargo cargo(Long id, String titulo) {
        Cargo cargo = new Cargo();
        ReflectionTestUtils.setField(cargo, "id", id);
        cargo.setTitulo(titulo);
        cargo.setPisoSalarial(new BigDecimal("3000.00"));
        cargo.setTetoSalarial(new BigDecimal("6000.00"));
        cargo.setAtivo(true);
        return cargo;
    }
}
