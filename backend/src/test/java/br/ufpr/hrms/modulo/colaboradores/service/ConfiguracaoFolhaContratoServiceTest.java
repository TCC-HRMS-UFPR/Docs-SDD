package br.ufpr.hrms.modulo.colaboradores.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.ufpr.hrms.exception.RecursoNaoEncontradoException;
import br.ufpr.hrms.modulo.colaboradores.DTO.AssociacaoCalculoContratualRequest;
import br.ufpr.hrms.modulo.colaboradores.DTO.AssociacaoCalculoContratualResponse;
import br.ufpr.hrms.modulo.colaboradores.DTO.ConfiguracaoFolhaContratoResponse;
import br.ufpr.hrms.modulo.colaboradores.DTO.EntradaContratualRequest;
import br.ufpr.hrms.modulo.colaboradores.DTO.EntradaContratualResponse;
import br.ufpr.hrms.modulo.colaboradores.DTO.ValorEntradaContratualRequest;
import br.ufpr.hrms.modulo.colaboradores.model.Cargo;
import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.model.ContratoTrabalho;
import br.ufpr.hrms.modulo.colaboradores.model.Departamento;
import br.ufpr.hrms.modulo.colaboradores.model.Empresa;
import br.ufpr.hrms.modulo.colaboradores.model.Estabelecimento;
import br.ufpr.hrms.modulo.colaboradores.model.EstadoCivil;
import br.ufpr.hrms.modulo.colaboradores.model.JornadaTrabalho;
import br.ufpr.hrms.modulo.colaboradores.model.Sexo;
import br.ufpr.hrms.modulo.colaboradores.model.StatusContrato;
import br.ufpr.hrms.modulo.colaboradores.model.TipoContrato;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.VariavelRequest;
import br.ufpr.hrms.modulo.folha_pagamento.exception.RegraFolhaPagamentoException;
import br.ufpr.hrms.modulo.folha_pagamento.exception.ConflitoFolhaPagamentoException;
import br.ufpr.hrms.modulo.folha_pagamento.model.EntradaContratual;
import br.ufpr.hrms.modulo.folha_pagamento.model.FluxoCalculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel;
import br.ufpr.hrms.modulo.folha_pagamento.model.Variavel;
import br.ufpr.hrms.modulo.folha_pagamento.repository.FluxoCalculoRepository;
import br.ufpr.hrms.modulo.folha_pagamento.service.MotorService;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class ConfiguracaoFolhaContratoServiceTest {

    private static final String FLUXO = "FOLHA_PAGAMENTO";
    private static final String MATRICULA = "MAT-0001";

    @Autowired
    private ConfiguracaoFolhaContratoService service;

    @Autowired
    private MotorService motorService;

    @Autowired
    private FluxoCalculoRepository fluxoCalculoRepository;

    @Autowired
    private EntityManager entityManager;

    private ContratoTrabalho contrato;

    private Long idSalarioBase;

    private Long idInsalubridade;

    private Long idHorasExtras;

    @BeforeEach
    void setUp() {
        FluxoCalculo fluxo = new FluxoCalculo();
        fluxo.setNome(FLUXO);
        fluxoCalculoRepository.saveAndFlush(fluxo);
        contrato = contrato(StatusContrato.ATIVO);

        idSalarioBase = motorService.criar(FLUXO,
                new VariavelRequest("SALARIO_BASE", TipoVariavel.CONTRATUAL, null, false, null)).id();
        idHorasExtras = motorService.criar(FLUXO,
                new VariavelRequest("HORAS_EXTRAS", TipoVariavel.ENTRADA, null, false, null)).id();
        idInsalubridade = motorService.criar(FLUXO, new VariavelRequest(
                "INSALUBRIDADE", TipoVariavel.CALCULO_CONTRATUAL, null, false, "#SALARIO_BASE * 0.2")).id();
    }

    @Test
    void addsAContractualValueAndRefusesASecondActiveOneForTheSameVariable() {
        EntradaContratualResponse entrada = service.adicionarEntrada(MATRICULA, entrada(idSalarioBase, "3000.00"));

        assertThat(entrada.nomeVariavel()).isEqualTo("SALARIO_BASE");
        assertThat(service.buscar(MATRICULA).entradasContratuais()).extracting(EntradaContratualResponse::id)
                .containsExactly(entrada.id());
        assertThatThrownBy(() -> service.adicionarEntrada(MATRICULA, entrada(idSalarioBase, "1.00")))
                .isInstanceOf(ConflitoFolhaPagamentoException.class);
    }

    @Test
    void refusesValuesForVariablesThatAreNotContractual() {
        assertThatThrownBy(() -> service.adicionarEntrada(MATRICULA, entrada(idHorasExtras, "1.00")))
                .isInstanceOf(ConflitoFolhaPagamentoException.class);
        assertThatThrownBy(() -> service.adicionarEntrada(MATRICULA, entrada(999_999L, "1.00")))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void refusesValuesForTheReservedRemuneracaoVariable() {
        Long idRemuneracao = motorService.criar(FLUXO, new VariavelRequest(
                Variavel.NOME_REMUNERACAO, TipoVariavel.CONTRATUAL, null, false, null)).id();

        assertThatThrownBy(() -> service.adicionarEntrada(MATRICULA, entrada(idRemuneracao, "5000.00")))
                .isInstanceOf(RegraFolhaPagamentoException.class);
    }

    @Test
    void editsAValueNeverUsedInAPayrollInPlace() {
        EntradaContratualResponse entrada = service.adicionarEntrada(MATRICULA, entrada(idSalarioBase, "3000.00"));

        EntradaContratualResponse alterada = service.alterarValorEntrada(MATRICULA, entrada.id(),
                new ValorEntradaContratualRequest(new BigDecimal("3200.00")));

        assertThat(alterada.id()).isEqualTo(entrada.id());
        assertThat(alterada.valor()).isEqualByComparingTo("3200.00");
    }

    @Test
    void deletingAValueKeepsTheRowAndAllowsANewOne() {
        EntradaContratualResponse entrada = service.adicionarEntrada(MATRICULA, entrada(idSalarioBase, "3000.00"));

        service.excluirEntrada(MATRICULA, entrada.id());
        entityManager.flush();

        assertThat(service.buscar(MATRICULA).entradasContratuais()).isEmpty();
        assertThat(entityManager.find(EntradaContratual.class, entrada.id()).getHoraExclusao()).isNotNull();
        assertThat(service.adicionarEntrada(MATRICULA, entrada(idSalarioBase, "3100.00")).id())
                .isNotEqualTo(entrada.id());
    }

    @Test
    void associatesOnlyContractualCalculationsOncePerContract() {
        AssociacaoCalculoContratualResponse associacao = service.adicionarAssociacao(MATRICULA,
                new AssociacaoCalculoContratualRequest(idInsalubridade));

        assertThat(associacao.nomeCalculo()).isEqualTo("INSALUBRIDADE");
        assertThatThrownBy(() -> service.adicionarAssociacao(MATRICULA,
                new AssociacaoCalculoContratualRequest(idInsalubridade)))
                .isInstanceOf(ConflitoFolhaPagamentoException.class);

        service.excluirAssociacao(MATRICULA, associacao.id());
        assertThat(service.buscar(MATRICULA).associacoesCalculo()).isEmpty();
    }

    @Test
    void closingTheConfigurationDeactivatesEverythingAndEndedContractsRefuseChanges() {
        service.adicionarEntrada(MATRICULA, entrada(idSalarioBase, "3000.00"));
        service.adicionarAssociacao(MATRICULA, new AssociacaoCalculoContratualRequest(idInsalubridade));

        service.encerrarConfiguracao(contrato);
        contrato.setStatus(StatusContrato.ENCERRADO);

        ConfiguracaoFolhaContratoResponse configuracao = service.buscar(MATRICULA);
        assertThat(configuracao.entradasContratuais()).isEmpty();
        assertThat(configuracao.associacoesCalculo()).isEmpty();
        assertThatThrownBy(() -> service.adicionarEntrada(MATRICULA, entrada(idSalarioBase, "1.00")))
                .isInstanceOf(ConflitoFolhaPagamentoException.class);
    }

    @Test
    void theApiReachesTheContractThatReceivesPayrollThroughTheColaboradorId() {
        assertThat(service.matriculaDoContratoVigente(contrato.getColaborador().getId())).isEqualTo(MATRICULA);

        contrato.setStatus(StatusContrato.AFASTADO);
        entityManager.flush();
        assertThat(service.matriculaDoContratoVigente(contrato.getColaborador().getId())).isEqualTo(MATRICULA);

        contrato.setStatus(StatusContrato.ENCERRADO);
        entityManager.flush();
        assertThatThrownBy(() -> service.matriculaDoContratoVigente(contrato.getColaborador().getId()))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void deletingAVariableAlsoDeletesItsContractRowsAtTheSameInstant() {
        EntradaContratualResponse entrada = service.adicionarEntrada(MATRICULA, entrada(idSalarioBase, "3000.00"));
        service.adicionarAssociacao(MATRICULA, new AssociacaoCalculoContratualRequest(idInsalubridade));

        // INSALUBRIDADE depende de SALARIO_BASE: sai primeiro.
        motorService.excluir(FLUXO, idInsalubridade);
        motorService.excluir(FLUXO, idSalarioBase);
        entityManager.flush();
        entityManager.clear();

        ConfiguracaoFolhaContratoResponse configuracao = service.buscar(MATRICULA);
        assertThat(configuracao.entradasContratuais()).isEmpty();
        assertThat(configuracao.associacoesCalculo()).isEmpty();
        assertThat(entityManager.find(EntradaContratual.class, entrada.id()).getHoraExclusao())
                .isAtSameInstantAs(entityManager.find(Variavel.class, idSalarioBase).getHoraExclusao());
    }

    @Test
    void listsTheVariablesEnabledForTheContract() {
        service.adicionarEntrada(MATRICULA, entrada(idSalarioBase, "3000.00"));
        service.adicionarAssociacao(MATRICULA, new AssociacaoCalculoContratualRequest(idInsalubridade));

        ConfiguracaoFolhaContratoResponse configuracao = service.buscar(MATRICULA);
        assertThat(configuracao.entradasContratuais()).extracting(EntradaContratualResponse::nomeVariavel)
                .containsExactly("SALARIO_BASE");
        assertThat(configuracao.associacoesCalculo()).extracting(AssociacaoCalculoContratualResponse::nomeCalculo)
                .containsExactly("INSALUBRIDADE");
    }

    private static EntradaContratualRequest entrada(Long idVariavel, String valor) {
        return new EntradaContratualRequest(idVariavel, new BigDecimal(valor));
    }

    // Estrutura mínima do módulo colaboradores para ter um contrato válido.
    private ContratoTrabalho contrato(StatusContrato status) {
        Empresa empresa = new Empresa();
        empresa.setRazaoSocial("Asgard Cloud Tecnologia Ltda.");
        empresa.setCnpjPrincipal("11222333000181");
        empresa.setEnquadramentoTributario("LUCRO_PRESUMIDO");
        empresa.setAliquotaRat(new BigDecimal("2.00"));
        empresa.setFatorFap(new BigDecimal("1.0000"));
        entityManager.persist(empresa);

        Estabelecimento estabelecimento = new Estabelecimento();
        estabelecimento.setNomeEstabelecimento("Matriz Curitiba");
        estabelecimento.setCnpj("11222333000181");
        estabelecimento.setEmpresa(empresa);
        entityManager.persist(estabelecimento);

        Departamento departamento = new Departamento();
        departamento.setNomeDepartamento("Recursos Humanos");
        departamento.setCentroCusto("RH-001");
        departamento.setEstabelecimento(estabelecimento);
        entityManager.persist(departamento);

        Cargo cargo = new Cargo();
        cargo.setTitulo("Analista de RH");
        cargo.setCbo("2524-05");
        cargo.setPisoSalarial(new BigDecimal("3000.00"));
        cargo.setTetoSalarial(new BigDecimal("5000.00"));
        cargo.setAtivo(true);
        entityManager.persist(cargo);

        JornadaTrabalho jornada = new JornadaTrabalho();
        jornada.setDescricao("220 horas mensais");
        jornada.setHorasSemanais(44);
        jornada.setHorasMensais(220);
        jornada.setAtivo(true);
        entityManager.persist(jornada);

        Colaborador colaborador = new Colaborador(
                "Maria de Souza", "11144477735", LocalDate.of(1995, 6, 15), Sexo.FEMININO, EstadoCivil.SOLTEIRO,
                "01001000", "Praça da Sé", "100", null, "Sé", "São Paulo", "SP");
        entityManager.persist(colaborador);

        ContratoTrabalho novo = new ContratoTrabalho();
        novo.setMatricula(MATRICULA);
        novo.setTipoContrato(TipoContrato.CLT_PRAZO_INDETERMINADO);
        novo.setDataAdmissao(LocalDate.of(2026, 1, 5));
        novo.setRemuneracaoAtual(new BigDecimal("3000.00"));
        novo.setStatus(status);
        novo.setClausulaAssecuratoria(false);
        novo.setColaborador(colaborador);
        novo.setCargo(cargo);
        novo.setDepartamento(departamento);
        novo.setJornadaTrabalho(jornada);
        entityManager.persist(novo);
        return novo;
    }
}
