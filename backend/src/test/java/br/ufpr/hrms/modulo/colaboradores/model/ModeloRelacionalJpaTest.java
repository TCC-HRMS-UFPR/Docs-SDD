package br.ufpr.hrms.modulo.colaboradores.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.ufpr.hrms.modulo.colaboradores.repository.AlteracaoContratualRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.CargoRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.ColaboradorRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.ContratoTrabalhoRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.DepartamentoRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.DependenteRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.EmpresaRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.EstabelecimentoRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.JornadaTrabalhoRepository;
import br.ufpr.hrms.modulo.folha_de_pagamento.model.ContratoRubrica;
import br.ufpr.hrms.modulo.folha_de_pagamento.model.Rubrica;
import br.ufpr.hrms.modulo.folha_de_pagamento.model.TipoRubrica;
import br.ufpr.hrms.modulo.folha_de_pagamento.model.TipoValorRubrica;
import br.ufpr.hrms.modulo.folha_de_pagamento.repository.ContratoRubricaRepository;
import br.ufpr.hrms.modulo.folha_de_pagamento.repository.RubricaRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class ModeloRelacionalJpaTest {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private EmpresaRepository empresaRepository;

    @Autowired
    private EstabelecimentoRepository estabelecimentoRepository;

    @Autowired
    private DepartamentoRepository departamentoRepository;

    @Autowired
    private CargoRepository cargoRepository;

    @Autowired
    private JornadaTrabalhoRepository jornadaRepository;

    @Autowired
    private ColaboradorRepository colaboradorRepository;

    @Autowired
    private ContratoTrabalhoRepository contratoRepository;

    @Autowired
    private DependenteRepository dependenteRepository;

    @Autowired
    private AlteracaoContratualRepository alteracaoRepository;

    @Autowired
    private RubricaRepository rubricaRepository;

    @Autowired
    private ContratoRubricaRepository contratoRubricaRepository;

    @Test
    void persistsTheStructuralHierarchyAndTheFutureAdmissionRelations() {
        Empresa empresa = empresaRepository.saveAndFlush(empresa());
        Estabelecimento estabelecimento = estabelecimentoRepository.saveAndFlush(estabelecimento(empresa));
        Colaborador colaborador = colaboradorRepository.saveAndFlush(colaborador());
        Departamento departamentoRaiz = departamentoRepository.saveAndFlush(departamento(estabelecimento));
        departamentoRaiz.setGestorResponsavel(colaborador);
        departamentoRaiz = departamentoRepository.saveAndFlush(departamentoRaiz);
        Departamento departamento = departamento(estabelecimento);
        departamento.setDepartamentoPai(departamentoRaiz);
        departamento.setGestorResponsavel(colaborador);
        departamento = departamentoRepository.saveAndFlush(departamento);
        Cargo cargo = cargoRepository.saveAndFlush(cargo());
        JornadaTrabalho jornada = jornadaRepository.saveAndFlush(jornada());

        ContratoTrabalho contrato = contratoRepository.saveAndFlush(
                contrato(colaborador, cargo, departamento, jornada));
        Dependente dependente = dependenteRepository.saveAndFlush(dependente(colaborador, "39053344705"));
        AlteracaoContratual alteracao = alteracaoRepository.saveAndFlush(alteracao(contrato, cargo, departamento, jornada));
        Rubrica rubrica = rubricaRepository.saveAndFlush(rubrica());
        ContratoRubrica contratoRubrica = contratoRubricaRepository.saveAndFlush(contratoRubrica(contrato, rubrica));

        entityManager.clear();

        Colaborador colaboradorRecuperado = colaboradorRepository.findById(colaborador.getId()).orElseThrow();
        ContratoTrabalho contratoRecuperado = contratoRepository.findById(contrato.getId()).orElseThrow();
        Dependente dependenteRecuperado = dependenteRepository.findById(dependente.getId()).orElseThrow();
        AlteracaoContratual alteracaoRecuperada = alteracaoRepository.findById(alteracao.getId()).orElseThrow();
        ContratoRubrica contratoRubricaRecuperada = contratoRubricaRepository.findById(contratoRubrica.getId())
                .orElseThrow();

        assertThat(colaboradorRecuperado.getContratos()).anySatisfy(
                contratoVinculado -> assertThat(contratoVinculado.getId()).isEqualTo(contrato.getId()));
        assertThat(colaboradorRecuperado.getDependentes()).anySatisfy(
                dependenteVinculado -> assertThat(dependenteVinculado.getId()).isEqualTo(dependente.getId()));
        assertThat(contratoRecuperado.getColaborador().getId()).isEqualTo(colaborador.getId());
        assertThat(contratoRecuperado.getCargo().getId()).isEqualTo(cargo.getId());
        assertThat(contratoRecuperado.getDepartamento().getEstabelecimento().getEmpresa().getId())
                .isEqualTo(empresa.getId());
        assertThat(contratoRecuperado.getDepartamento().getDepartamentoPai().getId())
                .isEqualTo(departamentoRaiz.getId());
        assertThat(contratoRecuperado.getDepartamento().getGestorResponsavel().getId())
                .isEqualTo(colaborador.getId());
        assertThat(contratoRecuperado.getJornadaTrabalho().getId()).isEqualTo(jornada.getId());
        assertThat(dependenteRecuperado.getColaborador().getId()).isEqualTo(colaborador.getId());
        assertThat(alteracaoRecuperada.getContrato().getId()).isEqualTo(contrato.getId());
        assertThat(alteracaoRecuperada.getCargo().getId()).isEqualTo(cargo.getId());
        assertThat(contratoRubricaRecuperada.getContrato().getId()).isEqualTo(contrato.getId());
        assertThat(contratoRubricaRecuperada.getRubrica().getId()).isEqualTo(rubrica.getId());
    }

    @Test
    void preservesTheCompositeDependentCpfConstraintPerCollaborator() {
        Colaborador colaborador = colaboradorRepository.saveAndFlush(colaborador());
        dependenteRepository.saveAndFlush(dependente(colaborador, "39053344705"));

        assertThatThrownBy(() -> dependenteRepository.saveAndFlush(dependente(colaborador, "39053344705")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private Empresa empresa() {
        Empresa empresa = new Empresa();
        empresa.setRazaoSocial("Asgard Cloud Tecnologia Ltda.");
        empresa.setCnpjPrincipal("11222333000181");
        empresa.setEnquadramentoTributario("LUCRO_PRESUMIDO");
        empresa.setAliquotaRat(new BigDecimal("2.00"));
        empresa.setFatorFap(new BigDecimal("1.0000"));
        return empresa;
    }

    private Estabelecimento estabelecimento(Empresa empresa) {
        Estabelecimento estabelecimento = new Estabelecimento();
        estabelecimento.setNomeEstabelecimento("Matriz Curitiba");
        estabelecimento.setCnpj("11222333000181");
        estabelecimento.setEmpresa(empresa);
        return estabelecimento;
    }

    private Departamento departamento(Estabelecimento estabelecimento) {
        Departamento departamento = new Departamento();
        departamento.setNomeDepartamento("Recursos Humanos");
        departamento.setCentroCusto("RH-001");
        departamento.setEstabelecimento(estabelecimento);
        return departamento;
    }

    private Cargo cargo() {
        Cargo cargo = new Cargo();
        cargo.setTitulo("Analista de RH");
        cargo.setCbo("2524-05");
        cargo.setPisoSalarial(new BigDecimal("3000.00"));
        cargo.setTetoSalarial(new BigDecimal("5000.00"));
        cargo.setAtivo(true);
        return cargo;
    }

    private JornadaTrabalho jornada() {
        JornadaTrabalho jornada = new JornadaTrabalho();
        jornada.setDescricao("220 horas mensais");
        jornada.setHorasSemanais(44);
        jornada.setHorasMensais(220);
        jornada.setAtivo(true);
        return jornada;
    }

    private Colaborador colaborador() {
        return new Colaborador(
                "Maria de Souza",
                "11144477735",
                LocalDate.of(1995, 6, 15),
                Sexo.FEMININO,
                EstadoCivil.SOLTEIRO,
                "01001000",
                "Praça da Sé",
                "100",
                null,
                "Sé",
                "São Paulo",
                "SP");
    }

    private ContratoTrabalho contrato(
            Colaborador colaborador,
            Cargo cargo,
            Departamento departamento,
            JornadaTrabalho jornada) {
        ContratoTrabalho contrato = new ContratoTrabalho();
        contrato.setMatricula("MAT-0001");
        contrato.setTipoContrato(TipoContrato.CLT_PRAZO_INDETERMINADO);
        contrato.setDataAdmissao(LocalDate.of(2026, 1, 5));
        contrato.setRemuneracaoAtual(new BigDecimal("3500.00"));
        contrato.setStatus(StatusContrato.ATIVO);
        contrato.setClausulaAssecuratoria(false);
        contrato.setColaborador(colaborador);
        contrato.setCargo(cargo);
        contrato.setDepartamento(departamento);
        contrato.setJornadaTrabalho(jornada);
        return contrato;
    }

    private Dependente dependente(Colaborador colaborador, String cpf) {
        Dependente dependente = new Dependente();
        dependente.setNomeCompleto("Dependente de teste");
        dependente.setCpf(cpf);
        dependente.setDataNascimento(LocalDate.of(2018, 4, 10));
        dependente.setGrauParentesco(GrauParentesco.FILHO_A);
        dependente.setIncideIrrf(true);
        dependente.setElegivelSalarioFamilia(true);
        dependente.setStatus(StatusDependente.ATIVO);
        dependente.setColaborador(colaborador);
        return dependente;
    }

    private AlteracaoContratual alteracao(
            ContratoTrabalho contrato,
            Cargo cargo,
            Departamento departamento,
            JornadaTrabalho jornada
    ) {
        AlteracaoContratual alteracao = new AlteracaoContratual();
        alteracao.setDataInicio(LocalDate.of(2026, 1, 5));
        alteracao.setCargo(cargo);
        alteracao.setDepartamento(departamento);
        alteracao.setJornadaTrabalho(jornada);
        alteracao.setTipoContrato(TipoContrato.CLT_PRAZO_INDETERMINADO);
        alteracao.setRemuneracaoAtual(new BigDecimal("3500.00"));
        alteracao.setClausulaAssecuratoria(false);
        alteracao.setMotivo(MotivoAlteracaoContratual.ADMISSAO);
        alteracao.setContrato(contrato);
        return alteracao;
    }

    private Rubrica rubrica() {
        Rubrica rubrica = new Rubrica();
        rubrica.setCodigoESocial("1000");
        rubrica.setDescricao("Auxílio teste");
        rubrica.setTipo(TipoRubrica.PROVENTO);
        rubrica.setTipoValor(TipoValorRubrica.VALOR_FIXO);
        rubrica.setValorFixo(new BigDecimal("250.00"));
        rubrica.setIncideInss(false);
        rubrica.setIncideFgts(false);
        rubrica.setIncideIrrf(false);
        rubrica.setAtivo(true);
        return rubrica;
    }

    private ContratoRubrica contratoRubrica(ContratoTrabalho contrato, Rubrica rubrica) {
        ContratoRubrica contratoRubrica = new ContratoRubrica();
        contratoRubrica.setContrato(contrato);
        contratoRubrica.setRubrica(rubrica);
        contratoRubrica.setInicioVigencia(LocalDate.of(2026, 1, 5));
        contratoRubrica.setValorAplicado(new BigDecimal("250.00"));
        return contratoRubrica;
    }
}
