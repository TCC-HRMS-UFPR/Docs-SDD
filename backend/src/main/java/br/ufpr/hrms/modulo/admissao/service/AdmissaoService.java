package br.ufpr.hrms.modulo.admissao.service;

import br.ufpr.hrms.exception.RecursoNaoEncontradoException;
import br.ufpr.hrms.modulo.admissao.DTO.AdmissaoCanceladaResponse;
import br.ufpr.hrms.modulo.admissao.DTO.AdmissaoCriadaResponse;
import br.ufpr.hrms.modulo.admissao.DTO.AdmissaoDetalheResponse;
import br.ufpr.hrms.modulo.admissao.DTO.AdmissaoEfetivadaResponse;
import br.ufpr.hrms.modulo.admissao.DTO.AtualizarContratoAdmissaoRequest;
import br.ufpr.hrms.modulo.admissao.DTO.AtualizarDadosPessoaisAdmissaoRequest;
import br.ufpr.hrms.modulo.admissao.DTO.AtualizarDependentesAdmissaoRequest;
import br.ufpr.hrms.modulo.admissao.DTO.ContratoAdmissaoResponse;
import br.ufpr.hrms.modulo.admissao.DTO.CriarAdmissaoRequest;
import br.ufpr.hrms.modulo.admissao.DTO.DependenteAdmissaoRequest;
import br.ufpr.hrms.modulo.admissao.DTO.DependenteAdmissaoResponse;
import br.ufpr.hrms.modulo.admissao.DTO.DependentesAdmissaoResponse;
import br.ufpr.hrms.modulo.admissao.DTO.DisponibilidadeCpfResponse;
import br.ufpr.hrms.modulo.admissao.DTO.RubricaContratoAdmissaoResponse;
import br.ufpr.hrms.modulo.admissao.exception.AdmissaoNaoCancelavelException;
import br.ufpr.hrms.modulo.admissao.exception.AdmissaoNaoEditavelException;
import br.ufpr.hrms.modulo.admissao.exception.AdmissaoNaoEfetivavelException;
import br.ufpr.hrms.modulo.admissao.exception.ContratoAdmissaoInvalidoException;
import br.ufpr.hrms.modulo.admissao.exception.CpfJaCadastradoException;
import br.ufpr.hrms.modulo.admissao.exception.DependentesDuplicadosException;
import br.ufpr.hrms.modulo.admissao.exception.EmailPessoalJaCadastradoException;
import br.ufpr.hrms.modulo.admissao.identidade.IdentidadeProvisionada;
import br.ufpr.hrms.modulo.admissao.identidade.IdentityProvisioningService;
import br.ufpr.hrms.modulo.admissao.notificacao.NotificacaoPrimeiroAcesso;
import br.ufpr.hrms.modulo.admissao.validation.DocumentoNormalizador;
import br.ufpr.hrms.modulo.auditoria.service.AuditoriaService;
import br.ufpr.hrms.modulo.colaboradores.model.AlteracaoContratual;
import br.ufpr.hrms.modulo.colaboradores.model.Cargo;
import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.model.ContratoTrabalho;
import br.ufpr.hrms.modulo.colaboradores.model.Departamento;
import br.ufpr.hrms.modulo.colaboradores.model.Dependente;
import br.ufpr.hrms.modulo.colaboradores.exception.DependenteInvalidoException;
import br.ufpr.hrms.modulo.colaboradores.model.JornadaTrabalho;
import br.ufpr.hrms.modulo.colaboradores.model.MotivoAlteracaoContratual;
import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;
import br.ufpr.hrms.modulo.colaboradores.model.StatusContrato;
import br.ufpr.hrms.modulo.colaboradores.model.StatusDependente;
import br.ufpr.hrms.modulo.colaboradores.repository.AlteracaoContratualRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.CargoRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.ColaboradorRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.ContratoTrabalhoRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.DepartamentoRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.DependenteRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.JornadaTrabalhoRepository;
import br.ufpr.hrms.modulo.folha_de_pagamento.model.ContratoRubrica;
import br.ufpr.hrms.modulo.folha_de_pagamento.model.Rubrica;
import br.ufpr.hrms.modulo.folha_de_pagamento.repository.ContratoRubricaRepository;
import br.ufpr.hrms.modulo.folha_de_pagamento.repository.RubricaRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class AdmissaoService {

    private static final Logger LOGGER = LoggerFactory.getLogger(AdmissaoService.class);

    private final ColaboradorRepository colaboradorRepository;
    private final DependenteRepository dependenteRepository;
    private final ContratoTrabalhoRepository contratoTrabalhoRepository;
    private final CargoRepository cargoRepository;
    private final DepartamentoRepository departamentoRepository;
    private final JornadaTrabalhoRepository jornadaTrabalhoRepository;
    private final RubricaRepository rubricaRepository;
    private final ContratoRubricaRepository contratoRubricaRepository;
    private final AlteracaoContratualRepository alteracaoContratualRepository;
    private final IdentityProvisioningService identityProvisioningService;
    private final NotificacaoPrimeiroAcesso notificacaoPrimeiroAcesso;
    private final AuditoriaService auditoriaService;

    public AdmissaoService(
            ColaboradorRepository colaboradorRepository,
            DependenteRepository dependenteRepository,
            ContratoTrabalhoRepository contratoTrabalhoRepository,
            CargoRepository cargoRepository,
            DepartamentoRepository departamentoRepository,
            JornadaTrabalhoRepository jornadaTrabalhoRepository,
            RubricaRepository rubricaRepository,
            ContratoRubricaRepository contratoRubricaRepository,
            AlteracaoContratualRepository alteracaoContratualRepository,
            IdentityProvisioningService identityProvisioningService,
            NotificacaoPrimeiroAcesso notificacaoPrimeiroAcesso,
            AuditoriaService auditoriaService
    ) {
        this.colaboradorRepository = colaboradorRepository;
        this.dependenteRepository = dependenteRepository;
        this.contratoTrabalhoRepository = contratoTrabalhoRepository;
        this.cargoRepository = cargoRepository;
        this.departamentoRepository = departamentoRepository;
        this.jornadaTrabalhoRepository = jornadaTrabalhoRepository;
        this.rubricaRepository = rubricaRepository;
        this.contratoRubricaRepository = contratoRubricaRepository;
        this.alteracaoContratualRepository = alteracaoContratualRepository;
        this.identityProvisioningService = identityProvisioningService;
        this.notificacaoPrimeiroAcesso = notificacaoPrimeiroAcesso;
        this.auditoriaService = auditoriaService;
    }

    @Transactional
    public AdmissaoCriadaResponse iniciar(CriarAdmissaoRequest request) {
        String cpf = DocumentoNormalizador.apenasDigitos(request.cpf());

        return colaboradorRepository.findByCpf(cpf)
                .map(colaborador -> reiniciarAdmissaoCancelada(colaborador, request))
                .orElseGet(() -> criarAdmissao(request, cpf));
    }

    @Transactional(readOnly = true)
    public DisponibilidadeCpfResponse verificarDisponibilidadeCpf(String cpf) {
        String cpfNormalizado = DocumentoNormalizador.apenasDigitos(cpf);
        boolean emUso = colaboradorRepository.existsByCpfAndStatusNot(cpfNormalizado, StatusColaborador.CANCELADA);
        return new DisponibilidadeCpfResponse(!emUso);
    }

    @Transactional(readOnly = true)
    public AdmissaoDetalheResponse buscar(Long id) {
        Colaborador colaborador = colaboradorRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Admissão"));
        return detalheDaAdmissao(colaborador);
    }

    @Transactional
    public AdmissaoCanceladaResponse cancelar(Long id) {
        Colaborador colaborador = colaboradorRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Admissão"));

        if (colaborador.getStatus() == StatusColaborador.CANCELADA) {
            return new AdmissaoCanceladaResponse(colaborador.getId(), colaborador.getStatus());
        }

        if (colaborador.getStatus() != StatusColaborador.ADMISSAO_EM_ANDAMENTO) {
            throw new AdmissaoNaoCancelavelException();
        }

        contratoTrabalhoRepository.findFirstByColaboradorIdAndStatusOrderByIdDesc(
                        colaborador.getId(),
                        StatusContrato.EM_ADMISSAO
                )
                .ifPresent(contrato -> {
                    contrato.cancelarRascunho();
                    contratoTrabalhoRepository.save(contrato);
                });
        colaborador.marcarComoCancelada();
        Colaborador salvo = colaboradorRepository.save(colaborador);
        auditoriaService.registrar("ADMISSAO_CANCELADA", "COLABORADOR", salvo.getId());
        return new AdmissaoCanceladaResponse(salvo.getId(), salvo.getStatus());
    }

    @Transactional
    public AdmissaoDetalheResponse atualizarDadosPessoais(
            Long admissaoId,
            AtualizarDadosPessoaisAdmissaoRequest request
    ) {
        Colaborador colaborador = buscarAdmissaoEmAndamento(admissaoId, true);
        contratoTrabalhoRepository.findFirstByColaboradorIdAndStatusOrderByIdDesc(
                colaborador.getId(), StatusContrato.EM_ADMISSAO
        ).ifPresent(contrato -> validarDatasDoContrato(request.dataNascimento(),
                contrato.getDataAdmissao(), contrato.getDataTerminoPrevista()));
        String emailPessoal = normalizarEmail(request.emailPessoal());
        validarEmailPessoalDisponivel(emailPessoal, colaborador.getId());
        colaborador.atualizarDadosPessoais(
                request.nomeCompleto().trim(),
                request.dataNascimento(),
                request.sexo(),
                request.estadoCivil(),
                DocumentoNormalizador.apenasDigitos(request.cep()),
                request.logradouro().trim(),
                request.numero().trim(),
                normalizarOpcional(request.complemento()),
                request.bairro().trim(),
                request.cidade().trim(),
                DocumentoNormalizador.uf(request.uf()),
                normalizarOpcional(request.rg()),
                emailPessoal,
                normalizarOpcional(request.telefone())
        );
        Colaborador salvo = colaboradorRepository.save(colaborador);
        auditoriaService.registrar("DADOS_PESSOAIS_ADMISSAO_ATUALIZADOS", "COLABORADOR", salvo.getId());
        return detalheDaAdmissao(salvo);
    }

    @Transactional
    public DependentesAdmissaoResponse atualizarDependentes(
            Long admissaoId,
            AtualizarDependentesAdmissaoRequest request
    ) {
        Colaborador colaborador = buscarAdmissaoEmAndamento(admissaoId, true);
        Set<String> cpfsRecebidos = normalizarCpfsUnicos(request.dependentes());
        Map<String, Dependente> dependentesPorCpf = dependenteRepository.findByColaboradorId(admissaoId).stream()
                .collect(Collectors.toMap(
                        Dependente::getCpf,
                        Function.identity(),
                        (primeiro, segundo) -> primeiro,
                        HashMap::new
                ));
        List<DependenteAdmissaoResponse> dependentes = request.dependentes().stream()
                .map(dependente -> salvarDependente(colaborador, dependentesPorCpf, dependente))
                .toList();

        dependentesPorCpf.values().stream()
                .filter(dependente -> dependente.getStatus() == StatusDependente.ATIVO)
                .filter(dependente -> !cpfsRecebidos.contains(dependente.getCpf()))
                .forEach(dependente -> {
                    dependente.setStatus(StatusDependente.INATIVO);
                    dependenteRepository.save(dependente);
                });

        auditoriaService.registrar("DEPENDENTES_ADMISSAO_ATUALIZADOS", "COLABORADOR", colaborador.getId());
        return new DependentesAdmissaoResponse(admissaoId, colaborador.getStatus(), dependentes);
    }

    @Transactional
    public ContratoAdmissaoResponse atualizarContrato(Long admissaoId, AtualizarContratoAdmissaoRequest request) {
        Colaborador colaborador = buscarAdmissaoEmAndamento(admissaoId, true);
        Cargo cargo = buscarCargoAtivo(request.cargoId());
        Departamento departamento = departamentoRepository.findById(request.departamentoId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Departamento"));
        JornadaTrabalho jornada = buscarJornadaAtiva(request.jornadaTrabalhoId());
        validarDatasDoContrato(colaborador.getDataNascimento(), request.dataAdmissao(), request.dataTerminoPrevista());
        validarRemuneracao(cargo, request.remuneracaoAtual());

        List<Rubrica> rubricas = buscarRubricasAtivas(request.rubricaIds());
        ContratoTrabalho contrato = contratoTrabalhoRepository
                .findFirstByColaboradorIdAndStatusOrderByIdDesc(colaborador.getId(), StatusContrato.EM_ADMISSAO)
                .orElseGet(ContratoTrabalho::new);
        contrato.salvarComoRascunho(
                request.tipoContrato(),
                request.dataAdmissao(),
                request.dataTerminoPrevista(),
                request.remuneracaoAtual(),
                request.clausulaAssecuratoria(),
                colaborador,
                cargo,
                departamento,
                jornada
        );
        ContratoTrabalho salvo = contratoTrabalhoRepository.saveAndFlush(contrato);
        contratoRubricaRepository.deleteByContratoId(salvo.getId());
        contratoRubricaRepository.saveAll(rubricas.stream()
                .map(rubrica -> criarContratoRubrica(salvo, rubrica))
                .toList());
        auditoriaService.registrar("CONTRATO_ADMISSAO_ATUALIZADO", "CONTRATO_TRABALHO", salvo.getId());
        return paraContratoResponse(salvo);
    }

    @Transactional
    public AdmissaoEfetivadaResponse efetivar(Long admissaoId) {
        Colaborador colaborador = colaboradorRepository.findByIdForUpdate(admissaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Admissão"));

        if (colaborador.getStatus() == StatusColaborador.ATIVO) {
            ContratoTrabalho contratoAtivo = contratoTrabalhoRepository
                    .findFirstByColaboradorIdAndStatusOrderByIdDesc(colaborador.getId(), StatusContrato.ATIVO)
                    .orElseThrow(() -> new AdmissaoNaoEfetivavelException("A admissão ativa não possui contrato vigente."));
            return new AdmissaoEfetivadaResponse(
                    colaborador.getId(),
                    colaborador.getStatus(),
                    contratoAtivo.getId(),
                    contratoAtivo.getMatricula()
            );
        }

        if (colaborador.getStatus() != StatusColaborador.ADMISSAO_EM_ANDAMENTO) {
            throw new AdmissaoNaoEfetivavelException("Somente admissões em andamento podem ser efetivadas.");
        }

        ContratoTrabalho contrato = contratoTrabalhoRepository
                .findFirstByColaboradorIdAndStatusOrderByIdDesc(colaborador.getId(), StatusContrato.EM_ADMISSAO)
                .orElseThrow(() -> new AdmissaoNaoEfetivavelException("Informe os dados contratuais antes de efetivar a admissão."));
        validarContratoAntesDaEfetivacao(colaborador, contrato);

        String emailPessoal = emailPessoalParaAcesso(colaborador);
        IdentidadeProvisionada identidade = identityProvisioningService.provisionarFuncionario(
                colaborador.getId(),
                colaborador.getNomeCompleto(),
                emailPessoal
        );
        registrarCompensacaoDaIdentidade(identidade.id());
        notificacaoPrimeiroAcesso.enviar(
                colaborador.getNomeCompleto(),
                emailPessoal,
                identidade.senhaTemporaria()
        );

        contrato.efetivar(gerarMatricula(contrato));
        colaborador.efetivar();
        contratoTrabalhoRepository.saveAndFlush(contrato);
        registrarAlteracaoInicial(contrato);
        auditoriaService.registrar("ADMISSAO_EFETIVADA", "COLABORADOR", colaborador.getId());

        return new AdmissaoEfetivadaResponse(
                colaborador.getId(),
                colaborador.getStatus(),
                contrato.getId(),
                contrato.getMatricula()
        );
    }

    private AdmissaoCriadaResponse criarAdmissao(CriarAdmissaoRequest request, String cpf) {
        String emailPessoal = normalizarEmail(request.emailPessoal());
        validarEmailPessoalDisponivel(emailPessoal, null);
        Colaborador colaborador = new Colaborador(
                request.nomeCompleto().trim(),
                cpf,
                request.dataNascimento(),
                request.sexo(),
                request.estadoCivil(),
                DocumentoNormalizador.apenasDigitos(request.cep()),
                request.logradouro().trim(),
                request.numero().trim(),
                normalizarOpcional(request.complemento()),
                request.bairro().trim(),
                request.cidade().trim(),
                DocumentoNormalizador.uf(request.uf()),
                normalizarOpcional(request.rg()),
                emailPessoal,
                normalizarOpcional(request.telefone())
        );

        try {
            Colaborador salvo = colaboradorRepository.saveAndFlush(colaborador);
            auditoriaService.registrar("ADMISSAO_INICIADA", "COLABORADOR", salvo.getId());
            return new AdmissaoCriadaResponse(salvo.getId(), salvo.getStatus());
        } catch (DataIntegrityViolationException exception) {
            if (violacaoDaConstraintCpf(exception)) {
                throw new CpfJaCadastradoException();
            }
            if (violacaoDaConstraint(exception, "uk_colaboradores_email_pessoal")) {
                throw new EmailPessoalJaCadastradoException();
            }
            throw exception;
        }
    }

    private AdmissaoCriadaResponse reiniciarAdmissaoCancelada(Colaborador colaborador, CriarAdmissaoRequest request) {
        if (colaborador.getStatus() != StatusColaborador.CANCELADA) {
            throw new CpfJaCadastradoException();
        }
        String emailPessoal = normalizarEmail(request.emailPessoal());
        validarEmailPessoalDisponivel(emailPessoal, colaborador.getId());

        colaborador.reiniciarAdmissao(
                request.nomeCompleto().trim(),
                request.dataNascimento(),
                request.sexo(),
                request.estadoCivil(),
                DocumentoNormalizador.apenasDigitos(request.cep()),
                request.logradouro().trim(),
                request.numero().trim(),
                normalizarOpcional(request.complemento()),
                request.bairro().trim(),
                request.cidade().trim(),
                DocumentoNormalizador.uf(request.uf()),
                normalizarOpcional(request.rg()),
                emailPessoal,
                normalizarOpcional(request.telefone())
        );
        inativarDependentesDaAdmissaoCancelada(colaborador.getId());
        Colaborador salvo = colaboradorRepository.saveAndFlush(colaborador);
        auditoriaService.registrar("ADMISSAO_REINICIADA", "COLABORADOR", salvo.getId());
        return new AdmissaoCriadaResponse(salvo.getId(), salvo.getStatus());
    }

    private Colaborador buscarAdmissaoEmAndamento(Long admissaoId, boolean bloquear) {
        Colaborador colaborador = (bloquear
                ? colaboradorRepository.findByIdForUpdate(admissaoId)
                : colaboradorRepository.findById(admissaoId))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Admissão"));
        if (colaborador.getStatus() != StatusColaborador.ADMISSAO_EM_ANDAMENTO) {
            throw new AdmissaoNaoEditavelException();
        }
        return colaborador;
    }

    private Cargo buscarCargoAtivo(Long cargoId) {
        Cargo cargo = cargoRepository.findById(cargoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cargo"));
        if (!Boolean.TRUE.equals(cargo.getAtivo())) {
            throw new ContratoAdmissaoInvalidoException("O cargo informado está inativo.");
        }
        return cargo;
    }

    private JornadaTrabalho buscarJornadaAtiva(Long jornadaId) {
        JornadaTrabalho jornada = jornadaTrabalhoRepository.findById(jornadaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Jornada de trabalho"));
        if (!Boolean.TRUE.equals(jornada.getAtivo())) {
            throw new ContratoAdmissaoInvalidoException("A jornada de trabalho informada está inativa.");
        }
        return jornada;
    }

    private List<Rubrica> buscarRubricasAtivas(List<Long> rubricaIds) {
        Set<Long> idsUnicos = new LinkedHashSet<>(rubricaIds);
        if (idsUnicos.size() != rubricaIds.size()) {
            throw new ContratoAdmissaoInvalidoException("A lista de rubricas contém itens duplicados.");
        }
        List<Rubrica> rubricas = rubricaRepository.findAllById(idsUnicos);
        if (rubricas.size() != idsUnicos.size()) {
            throw new RecursoNaoEncontradoException("Rubrica");
        }
        if (rubricas.stream().anyMatch(rubrica -> !Boolean.TRUE.equals(rubrica.getAtivo()))) {
            throw new ContratoAdmissaoInvalidoException("A lista de rubricas contém item inativo.");
        }
        return rubricas;
    }

    private void validarDatasDoContrato(LocalDate dataNascimento, LocalDate dataAdmissao, LocalDate dataTerminoPrevista) {
        if (!dataAdmissao.isAfter(dataNascimento)) {
            throw new ContratoAdmissaoInvalidoException("A data de admissão deve ser posterior à data de nascimento.");
        }
        if (dataTerminoPrevista != null && !dataTerminoPrevista.isAfter(dataAdmissao)) {
            throw new ContratoAdmissaoInvalidoException(
                    "A data de término prevista deve ser posterior à data de admissão."
            );
        }
    }

    private void validarRemuneracao(Cargo cargo, BigDecimal remuneracao) {
        if (remuneracao.compareTo(cargo.getPisoSalarial()) < 0 || remuneracao.compareTo(cargo.getTetoSalarial()) > 0) {
            throw new ContratoAdmissaoInvalidoException("A remuneração deve respeitar a faixa salarial do cargo.");
        }
    }

    private void validarContratoAntesDaEfetivacao(Colaborador colaborador, ContratoTrabalho contrato) {
        if (!StringUtils.hasText(colaborador.getEmailPessoal())) {
            throw new AdmissaoNaoEfetivavelException("Informe o e-mail pessoal antes de efetivar a admissão.");
        }
        if (!Boolean.TRUE.equals(contrato.getCargo().getAtivo())) {
            throw new AdmissaoNaoEfetivavelException("O cargo do contrato foi inativado antes da efetivação.");
        }
        if (!Boolean.TRUE.equals(contrato.getJornadaTrabalho().getAtivo())) {
            throw new AdmissaoNaoEfetivavelException("A jornada do contrato foi inativada antes da efetivação.");
        }
        validarDatasDoContrato(colaborador.getDataNascimento(), contrato.getDataAdmissao(), contrato.getDataTerminoPrevista());
        validarRemuneracao(contrato.getCargo(), contrato.getRemuneracaoAtual());
    }

    private ContratoRubrica criarContratoRubrica(ContratoTrabalho contrato, Rubrica rubrica) {
        ContratoRubrica contratoRubrica = new ContratoRubrica();
        contratoRubrica.setContrato(contrato);
        contratoRubrica.setRubrica(rubrica);
        contratoRubrica.setInicioVigencia(contrato.getDataAdmissao());
        return contratoRubrica;
    }

    private void registrarAlteracaoInicial(ContratoTrabalho contrato) {
        AlteracaoContratual alteracao = new AlteracaoContratual();
        alteracao.setDataInicio(contrato.getDataAdmissao());
        alteracao.setCargo(contrato.getCargo());
        alteracao.setDepartamento(contrato.getDepartamento());
        alteracao.setJornadaTrabalho(contrato.getJornadaTrabalho());
        alteracao.setTipoContrato(contrato.getTipoContrato());
        alteracao.setDataTerminoPrevista(contrato.getDataTerminoPrevista());
        alteracao.setRemuneracaoAtual(contrato.getRemuneracaoAtual());
        alteracao.setClausulaAssecuratoria(contrato.getClausulaAssecuratoria());
        alteracao.setMotivo(MotivoAlteracaoContratual.ADMISSAO);
        alteracao.setContrato(contrato);
        alteracaoContratualRepository.save(alteracao);
    }

    private AdmissaoDetalheResponse detalheDaAdmissao(Colaborador colaborador) {
        ContratoTrabalho contrato = contratoDaAdmissao(colaborador.getId()).orElse(null);
        List<DependenteAdmissaoResponse> dependentes = dependenteRepository.findByColaboradorId(colaborador.getId()).stream()
                .filter(dependente -> dependente.getStatus() == StatusDependente.ATIVO)
                .map(this::paraDependenteResponse)
                .toList();
        return new AdmissaoDetalheResponse(
                colaborador.getId(),
                colaborador.getStatus(),
                colaborador.getNomeCompleto(),
                colaborador.getCpf(),
                colaborador.getDataNascimento(),
                colaborador.getSexo(),
                colaborador.getEstadoCivil(),
                colaborador.getRg(),
                colaborador.getEmailPessoal(),
                colaborador.getTelefone(),
                colaborador.getCep(),
                colaborador.getLogradouro(),
                colaborador.getNumero(),
                colaborador.getComplemento(),
                colaborador.getBairro(),
                colaborador.getCidade(),
                colaborador.getUf(),
                dependentes,
                contrato == null ? null : paraContratoResponse(contrato)
        );
    }

    private void registrarCompensacaoDaIdentidade(String identidadeId) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != TransactionSynchronization.STATUS_COMMITTED) {
                    try {
                        identityProvisioningService.remover(identidadeId);
                    } catch (RuntimeException exception) {
                        LOGGER.error(
                                "Não foi possível compensar o provisionamento de identidade ({})",
                                exception.getClass().getSimpleName()
                        );
                    }
                }
            }
        });
    }

    private String gerarMatricula(ContratoTrabalho contrato) {
        if (contrato.getId() == null) {
            throw new AdmissaoNaoEfetivavelException("O contrato de admissão não possui identificação persistida.");
        }
        return String.format(Locale.ROOT, "MAT-%08d", contrato.getId());
    }

    private java.util.Optional<ContratoTrabalho> contratoDaAdmissao(Long colaboradorId) {
        return contratoTrabalhoRepository.findFirstByColaboradorIdAndStatusOrderByIdDesc(
                        colaboradorId,
                        StatusContrato.EM_ADMISSAO
                )
                .or(() -> contratoTrabalhoRepository.findFirstByColaboradorIdAndStatusOrderByIdDesc(
                        colaboradorId,
                        StatusContrato.ATIVO
                ));
    }

    private ContratoAdmissaoResponse paraContratoResponse(ContratoTrabalho contrato) {
        List<RubricaContratoAdmissaoResponse> rubricas = contratoRubricaRepository.findAllByContratoId(contrato.getId()).stream()
                .map(contratoRubrica -> new RubricaContratoAdmissaoResponse(
                        contratoRubrica.getId(),
                        contratoRubrica.getRubrica().getId(),
                        contratoRubrica.getRubrica().getCodigoESocial(),
                        contratoRubrica.getRubrica().getDescricao(),
                        contratoRubrica.getRubrica().getTipo(),
                        contratoRubrica.getRubrica().getTipoValor()
                ))
                .toList();
        return new ContratoAdmissaoResponse(
                contrato.getId(),
                contrato.getMatricula(),
                contrato.getTipoContrato(),
                contrato.getDataAdmissao(),
                contrato.getDataTerminoPrevista(),
                contrato.getRemuneracaoAtual(),
                contrato.getClausulaAssecuratoria(),
                contrato.getStatus(),
                contrato.getCargo().getId(),
                contrato.getDepartamento().getId(),
                contrato.getJornadaTrabalho().getId(),
                rubricas
        );
    }

    private DependenteAdmissaoResponse salvarDependente(
            Colaborador colaborador,
            Map<String, Dependente> dependentesPorCpf,
            DependenteAdmissaoRequest request
    ) {
        String cpf = DocumentoNormalizador.apenasDigitos(request.cpf());
        validarElegibilidadeSalarioFamilia(request.dataNascimento(), request.elegivelSalarioFamilia());
        Dependente dependente = dependentesPorCpf.get(cpf);
        if (dependente == null) {
            dependente = new Dependente();
            dependente.setColaborador(colaborador);
        }

        dependente.setNomeCompleto(request.nomeCompleto().trim());
        dependente.setCpf(cpf);
        dependente.setDataNascimento(request.dataNascimento());
        dependente.setGrauParentesco(request.grauParentesco());
        dependente.setIncideIrrf(request.incideIrrf());
        dependente.setElegivelSalarioFamilia(request.elegivelSalarioFamilia());
        dependente.setStatus(StatusDependente.ATIVO);

        Dependente salvo = dependenteRepository.save(dependente);
        return paraDependenteResponse(salvo);
    }

    private DependenteAdmissaoResponse paraDependenteResponse(Dependente dependente) {
        return new DependenteAdmissaoResponse(
                dependente.getId(),
                dependente.getNomeCompleto(),
                dependente.getCpf(),
                dependente.getDataNascimento(),
                dependente.getGrauParentesco(),
                dependente.getIncideIrrf(),
                dependente.getElegivelSalarioFamilia()
        );
    }

    private Set<String> normalizarCpfsUnicos(List<DependenteAdmissaoRequest> dependentes) {
        Set<String> cpfs = new LinkedHashSet<>();
        for (DependenteAdmissaoRequest dependente : dependentes) {
            if (!cpfs.add(DocumentoNormalizador.apenasDigitos(dependente.cpf()))) {
                throw new DependentesDuplicadosException();
            }
        }
        return cpfs;
    }

    private void validarElegibilidadeSalarioFamilia(LocalDate dataNascimento, Boolean elegivelSalarioFamilia) {
        if (Boolean.TRUE.equals(elegivelSalarioFamilia)
                && !dataNascimento.plusYears(15).isAfter(LocalDate.now(java.time.Clock.systemUTC()))) {
            throw new DependenteInvalidoException(
                    "A elegibilidade ao salário-família por idade é permitida somente até 14 anos."
            );
        }
    }

    private void inativarDependentesDaAdmissaoCancelada(Long admissaoId) {
        dependenteRepository.findByColaboradorId(admissaoId).stream()
                .filter(dependente -> dependente.getStatus() == StatusDependente.ATIVO)
                .forEach(dependente -> {
                    dependente.setStatus(StatusDependente.INATIVO);
                    dependenteRepository.save(dependente);
                });
    }

    private String emailPessoalParaAcesso(Colaborador colaborador) {
        if (!StringUtils.hasText(colaborador.getEmailPessoal())) {
            throw new AdmissaoNaoEfetivavelException("Informe o e-mail pessoal antes de efetivar a admissão.");
        }
        return normalizarEmail(colaborador.getEmailPessoal());
    }

    private void validarEmailPessoalDisponivel(String emailPessoal, Long colaboradorId) {
        if (colaboradorRepository.existsByEmailPessoalAndIdNot(emailPessoal, colaboradorId)) {
            throw new EmailPessoalJaCadastradoException();
        }
    }

    private String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizarOpcional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private boolean violacaoDaConstraintCpf(DataIntegrityViolationException exception) {
        return violacaoDaConstraint(exception, "uk_colaboradores_cpf");
    }

    private boolean violacaoDaConstraint(DataIntegrityViolationException exception, String nomeDaConstraint) {
        Throwable causa = exception.getCause();

        while (causa != null) {
            if (causa instanceof ConstraintViolationException constraintViolation
                    && nomeDaConstraint.equals(constraintViolation.getConstraintName())) {
                return true;
            }
            causa = causa.getCause();
        }

        return false;
    }
}
