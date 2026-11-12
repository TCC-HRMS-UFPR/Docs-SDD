package br.ufpr.hrms.modulo.colaboradores.service;

import br.ufpr.hrms.exception.RecursoNaoEncontradoException;
import br.ufpr.hrms.modulo.admissao.exception.EmailPessoalJaCadastradoException;
import br.ufpr.hrms.modulo.admissao.identidade.IdentityProvisioningService;
import br.ufpr.hrms.modulo.admissao.validation.DocumentoNormalizador;
import br.ufpr.hrms.modulo.auditoria.service.AuditoriaService;
import br.ufpr.hrms.modulo.colaboradores.DTO.AtualizarContratoColaboradorRequest;
import br.ufpr.hrms.modulo.colaboradores.DTO.AtualizarDadosPessoaisColaboradorRequest;
import br.ufpr.hrms.modulo.colaboradores.DTO.ColaboradorAtivoDetalheResponse;
import br.ufpr.hrms.modulo.colaboradores.DTO.ColaboradorAtivoResumoResponse;
import br.ufpr.hrms.modulo.colaboradores.DTO.ContratoAtivoResponse;
import br.ufpr.hrms.modulo.colaboradores.DTO.DependenteColaboradorRequest;
import br.ufpr.hrms.modulo.colaboradores.DTO.DependenteColaboradorResponse;
import br.ufpr.hrms.modulo.colaboradores.DTO.HistoricoCadastralColaboradorResponse;
import br.ufpr.hrms.modulo.colaboradores.DTO.HistoricoContratualResponse;
import br.ufpr.hrms.modulo.colaboradores.DTO.RubricaContratoAtivoResponse;
import br.ufpr.hrms.modulo.colaboradores.exception.AlteracaoContratualInvalidaException;
import br.ufpr.hrms.modulo.colaboradores.exception.DependenteInvalidoException;
import br.ufpr.hrms.modulo.colaboradores.model.AlteracaoContratual;
import br.ufpr.hrms.modulo.colaboradores.model.Cargo;
import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.model.ContratoTrabalho;
import br.ufpr.hrms.modulo.colaboradores.model.Departamento;
import br.ufpr.hrms.modulo.colaboradores.model.Dependente;
import br.ufpr.hrms.modulo.colaboradores.model.EstadoCivil;
import br.ufpr.hrms.modulo.colaboradores.model.HistoricoCadastralColaborador;
import br.ufpr.hrms.modulo.colaboradores.model.JornadaTrabalho;
import br.ufpr.hrms.modulo.colaboradores.model.Sexo;
import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;
import br.ufpr.hrms.modulo.colaboradores.model.StatusContrato;
import br.ufpr.hrms.modulo.colaboradores.model.StatusDependente;
import br.ufpr.hrms.modulo.colaboradores.repository.AlteracaoContratualRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.CargoRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.ColaboradorRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.ContratoTrabalhoRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.DepartamentoRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.DependenteRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.HistoricoCadastralColaboradorRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.JornadaTrabalhoRepository;
import br.ufpr.hrms.modulo.folha_de_pagamento.model.ContratoRubrica;
import br.ufpr.hrms.modulo.folha_de_pagamento.model.Rubrica;
import br.ufpr.hrms.modulo.folha_de_pagamento.repository.ContratoRubricaRepository;
import br.ufpr.hrms.modulo.folha_de_pagamento.repository.RubricaRepository;
import br.ufpr.hrms.modulo.folha_pagamento.model.Variavel;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel;
import java.util.ArrayList;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class GestaoColaboradorService {

    private static final Logger LOGGER = LoggerFactory.getLogger(GestaoColaboradorService.class);

    private final ColaboradorRepository colaboradorRepository;
    private final ContratoTrabalhoRepository contratoTrabalhoRepository;
    private final CargoRepository cargoRepository;
    private final DepartamentoRepository departamentoRepository;
    private final JornadaTrabalhoRepository jornadaTrabalhoRepository;
    private final RubricaRepository rubricaRepository;
    private final ContratoRubricaRepository contratoRubricaRepository;
    private final AlteracaoContratualRepository alteracaoContratualRepository;
    private final HistoricoCadastralColaboradorRepository historicoCadastralRepository;
    private final DependenteRepository dependenteRepository;
    private final IdentityProvisioningService identityProvisioningService;
    private final AuditoriaService auditoriaService;
    private final Clock clock;

    public GestaoColaboradorService(
            ColaboradorRepository colaboradorRepository,
            ContratoTrabalhoRepository contratoTrabalhoRepository,
            CargoRepository cargoRepository,
            DepartamentoRepository departamentoRepository,
            JornadaTrabalhoRepository jornadaTrabalhoRepository,
            RubricaRepository rubricaRepository,
            ContratoRubricaRepository contratoRubricaRepository,
            AlteracaoContratualRepository alteracaoContratualRepository,
            HistoricoCadastralColaboradorRepository historicoCadastralRepository,
            DependenteRepository dependenteRepository,
            IdentityProvisioningService identityProvisioningService,
            AuditoriaService auditoriaService
    ) {
        this.colaboradorRepository = colaboradorRepository;
        this.contratoTrabalhoRepository = contratoTrabalhoRepository;
        this.cargoRepository = cargoRepository;
        this.departamentoRepository = departamentoRepository;
        this.jornadaTrabalhoRepository = jornadaTrabalhoRepository;
        this.rubricaRepository = rubricaRepository;
        this.contratoRubricaRepository = contratoRubricaRepository;
        this.alteracaoContratualRepository = alteracaoContratualRepository;
        this.historicoCadastralRepository = historicoCadastralRepository;
        this.dependenteRepository = dependenteRepository;
        this.identityProvisioningService = identityProvisioningService;
        this.auditoriaService = auditoriaService;
        this.clock = Clock.systemUTC();
    }

    @Transactional(readOnly = true)
    public List<ColaboradorAtivoResumoResponse> listarAtivos(String busca) {
        String termo = busca == null ? "" : busca.trim().toLowerCase(Locale.ROOT);
        return contratoTrabalhoRepository.findAllAtivosComDadosParaResumo(
                        StatusColaborador.ATIVO,
                        StatusContrato.ATIVO
                ).stream()
                .filter(contrato -> correspondeBusca(contrato.getColaborador(), contrato, termo))
                .map(contrato -> paraResumo(contrato.getColaborador(), contrato))
                .toList();
    }

    @Transactional(readOnly = true)
    public ColaboradorAtivoDetalheResponse buscarAtivo(Long colaboradorId) {
        Colaborador colaborador = buscarColaboradorAtivo(colaboradorId, false);
        return paraDetalhe(colaborador, contratoAtivo(colaborador.getId()));
    }

    @Transactional
    public ColaboradorAtivoDetalheResponse atualizarDadosPessoais(
            Long colaboradorId,
            AtualizarDadosPessoaisColaboradorRequest request
    ) {
        Colaborador colaborador = buscarColaboradorAtivo(colaboradorId, true);
        DadosPessoaisSnapshot anterior = snapshot(colaborador);
        DadosPessoaisSnapshot novosDados = snapshotNormalizado(request);
        if (anterior.equals(novosDados)) {
            return paraDetalhe(colaborador, contratoAtivo(colaborador.getId()));
        }

        boolean perfilDeAcessoAlterado = !anterior.nomeCompleto().equals(novosDados.nomeCompleto())
                || !java.util.Objects.equals(anterior.emailPessoal(), novosDados.emailPessoal());
        if (perfilDeAcessoAlterado) {
            validarEmailPessoalDisponivel(novosDados.emailPessoal(), colaborador.getId());
            identityProvisioningService.atualizarPerfilFuncionario(
                    colaborador.getId(),
                    novosDados.nomeCompleto(),
                    novosDados.emailPessoal()
            );
            registrarCompensacaoDoPerfil(colaborador.getId(), anterior.nomeCompleto(), anterior.emailPessoal());
        }

        colaborador.atualizarDadosPessoais(
                novosDados.nomeCompleto(),
                colaborador.getDataNascimento(),
                novosDados.sexo(),
                novosDados.estadoCivil(),
                novosDados.cep(),
                novosDados.logradouro(),
                novosDados.numero(),
                novosDados.complemento(),
                novosDados.bairro(),
                novosDados.cidade(),
                novosDados.uf(),
                novosDados.rg(),
                novosDados.emailPessoal(),
                novosDados.telefone()
        );
        colaboradorRepository.save(colaborador);
        historicoCadastralRepository.save(new HistoricoCadastralColaborador(
                colaborador,
                Instant.now(clock),
                auditoriaService.identificadorAtorAtual(),
                serializar(camposAlterados(anterior, novosDados, true)),
                serializar(camposAlterados(anterior, novosDados, false))
        ));
        auditoriaService.registrar("DADOS_PESSOAIS_COLABORADOR_ATUALIZADOS", "COLABORADOR", colaborador.getId());
        return paraDetalhe(colaborador, contratoAtivo(colaborador.getId()));
    }

    @Transactional
    public ColaboradorAtivoDetalheResponse atualizarContrato(
            Long colaboradorId,
            AtualizarContratoColaboradorRequest request
    ) {
        Colaborador colaborador = buscarColaboradorAtivo(colaboradorId, true);
        ContratoTrabalho contrato = contratoAtivo(colaborador.getId());
        validarPermissaoParaAlteracaoContratual(contrato, request);
        Cargo cargo = buscarCargoAtivo(request.cargoId());
        Departamento departamento = departamentoRepository.findById(request.departamentoId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Departamento"));
        JornadaTrabalho jornada = buscarJornadaAtiva(request.jornadaTrabalhoId());
        validarDatas(request.dataVigencia(), request.dataTerminoPrevista(), contrato);
        validarRemuneracao(cargo, request.remuneracaoAtual());
        List<Rubrica> rubricas = buscarRubricasAtivas(request.rubricaIds());
        List<ContratoRubrica> rubricasVigentes = contratoRubricaRepository
                .findAllByContratoIdAndFimVigenciaIsNull(contrato.getId());
        if (!houveAlteracaoContratual(contrato, cargo, departamento, jornada, rubricas, rubricasVigentes, request)) {
            throw new AlteracaoContratualInvalidaException("Informe ao menos uma alteração contratual efetiva.");
        }

        AlteracaoContratual vigenciaAtual = alteracaoContratualRepository
                .findFirstByContratoIdAndDataFimIsNullOrderByDataInicioDesc(contrato.getId())
                .orElseThrow(() -> new AlteracaoContratualInvalidaException(
                        "O contrato ativo não possui uma vigência inicial registrada."
                ));
        if (!request.dataVigencia().isAfter(vigenciaAtual.getDataInicio())) {
            throw new AlteracaoContratualInvalidaException(
                    "A nova vigência deve ser posterior ao início da vigência atual."
            );
        }

        LocalDate fimDaVigenciaAnterior = request.dataVigencia().minusDays(1);
        vigenciaAtual.setDataFim(fimDaVigenciaAnterior);
        rubricasVigentes.forEach(rubrica -> rubrica.setFimVigencia(fimDaVigenciaAnterior));
        contrato.atualizarContratoAtivo(
                request.tipoContrato(),
                request.dataTerminoPrevista(),
                request.remuneracaoAtual(),
                request.clausulaAssecuratoria(),
                cargo,
                departamento,
                jornada
        );
        contratoTrabalhoRepository.save(contrato);
        alteracaoContratualRepository.save(vigenciaAtual);
        contratoRubricaRepository.saveAll(rubricasVigentes);

        AlteracaoContratual novaVigencia = new AlteracaoContratual();
        novaVigencia.setContrato(contrato);
        novaVigencia.setDataInicio(request.dataVigencia());
        novaVigencia.setCargo(cargo);
        novaVigencia.setDepartamento(departamento);
        novaVigencia.setJornadaTrabalho(jornada);
        novaVigencia.setTipoContrato(request.tipoContrato());
        novaVigencia.setDataTerminoPrevista(request.dataTerminoPrevista());
        novaVigencia.setRemuneracaoAtual(request.remuneracaoAtual());
        novaVigencia.setClausulaAssecuratoria(request.clausulaAssecuratoria());
        novaVigencia.setMotivo(request.motivo());
        alteracaoContratualRepository.save(novaVigencia);
        contratoRubricaRepository.saveAll(rubricas.stream()
                .map(rubrica -> novaContratoRubrica(contrato, rubrica, request.dataVigencia()))
                .toList());
        auditoriaService.registrar("CONTRATO_COLABORADOR_ATUALIZADO", "CONTRATO_TRABALHO", contrato.getId());
        return paraDetalhe(colaborador, contrato);
    }

    @Transactional(readOnly = true)
    public List<HistoricoCadastralColaboradorResponse> historicoCadastral(Long colaboradorId) {
        buscarColaboradorAtivo(colaboradorId, false);
        return historicoCadastralRepository.findAllByColaboradorIdOrderByAlteradoEmDesc(colaboradorId).stream()
                .map(historico -> new HistoricoCadastralColaboradorResponse(
                        historico.getId(),
                        historico.getAlteradoEm(),
                        historico.getAlteradoPor(),
                        historico.getDadosAnteriores(),
                        historico.getDadosNovos()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<HistoricoContratualResponse> historicoContratual(Long colaboradorId) {
        buscarColaboradorAtivo(colaboradorId, false);
        ContratoTrabalho contrato = contratoAtivo(colaboradorId);
        List<ContratoRubrica> rubricas = contratoRubricaRepository.findAllByContratoId(contrato.getId());
        return alteracaoContratualRepository.findAllByContratoIdOrderByDataInicioDesc(contrato.getId()).stream()
                .map(alteracao -> paraHistoricoContratual(alteracao, rubricas))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DependenteColaboradorResponse> listarDependentes(Long colaboradorId) {
        buscarColaboradorAtivo(colaboradorId, false);
        return dependenteRepository.findByColaboradorId(colaboradorId).stream()
                .filter(dependente -> dependente.getStatus() == StatusDependente.ATIVO)
                .map(this::paraDependenteResponse)
                .toList();
    }

    @Transactional
    public DependenteColaboradorResponse criarDependente(
            Long colaboradorId,
            DependenteColaboradorRequest request
    ) {
        Colaborador colaborador = buscarColaboradorAtivo(colaboradorId, true);
        String cpf = DocumentoNormalizador.apenasDigitos(request.cpf());
        Dependente existente = dependenteRepository.findByColaboradorId(colaboradorId).stream()
                .filter(dependente -> cpf.equals(dependente.getCpf()))
                .findFirst()
                .orElse(null);
        if (existente != null && existente.getStatus() == StatusDependente.ATIVO) {
            throw new DependenteInvalidoException("Esse CPF já está cadastrado para este colaborador.");
        }
        Dependente dependente = existente == null ? new Dependente() : existente;
        if (existente == null) {
            dependente.setColaborador(colaborador);
        }
        atualizarDependente(dependente, request, cpf);
        Dependente salvo = dependenteRepository.save(dependente);
        auditoriaService.registrar("DEPENDENTE_COLABORADOR_CRIADO", "DEPENDENTE", salvo.getId());
        return paraDependenteResponse(salvo);
    }

    @Transactional
    public DependenteColaboradorResponse atualizarDependente(
            Long colaboradorId,
            Long dependenteId,
            DependenteColaboradorRequest request
    ) {
        buscarColaboradorAtivo(colaboradorId, true);
        Dependente dependente = dependenteRepository.findByIdAndColaboradorId(dependenteId, colaboradorId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Dependente"));
        String cpf = DocumentoNormalizador.apenasDigitos(request.cpf());
        boolean cpfDuplicado = dependenteRepository.findByColaboradorId(colaboradorId).stream()
                .anyMatch(outro -> !outro.getId().equals(dependenteId) && cpf.equals(outro.getCpf()));
        if (cpfDuplicado) {
            throw new DependenteInvalidoException("Esse CPF já está cadastrado para este colaborador.");
        }
        atualizarDependente(dependente, request, cpf);
        Dependente salvo = dependenteRepository.save(dependente);
        auditoriaService.registrar("DEPENDENTE_COLABORADOR_ATUALIZADO", "DEPENDENTE", salvo.getId());
        return paraDependenteResponse(salvo);
    }

    @Transactional
    public void inativarDependente(Long colaboradorId, Long dependenteId) {
        buscarColaboradorAtivo(colaboradorId, true);
        Dependente dependente = dependenteRepository.findByIdAndColaboradorId(dependenteId, colaboradorId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Dependente"));
        if (dependente.getStatus() == StatusDependente.INATIVO) {
            return;
        }
        dependente.setStatus(StatusDependente.INATIVO);
        dependenteRepository.save(dependente);
        auditoriaService.registrar("DEPENDENTE_COLABORADOR_INATIVADO", "DEPENDENTE", dependente.getId());
    }

    private Colaborador buscarColaboradorAtivo(Long colaboradorId, boolean bloquear) {
        Colaborador colaborador = (bloquear
                ? colaboradorRepository.findByIdForUpdate(colaboradorId)
                : colaboradorRepository.findById(colaboradorId))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Colaborador ativo"));
        if (colaborador.getStatus() != StatusColaborador.ATIVO) {
            throw new RecursoNaoEncontradoException("Colaborador ativo");
        }
        return colaborador;
    }

    private void atualizarDependente(
            Dependente dependente,
            DependenteColaboradorRequest request,
            String cpf
    ) {
        validarElegibilidadeSalarioFamilia(request.dataNascimento(), request.elegivelSalarioFamilia());
        dependente.setNomeCompleto(request.nomeCompleto().trim());
        dependente.setCpf(cpf);
        dependente.setDataNascimento(request.dataNascimento());
        dependente.setGrauParentesco(request.grauParentesco());
        dependente.setIncideIrrf(request.incideIrrf());
        dependente.setElegivelSalarioFamilia(request.elegivelSalarioFamilia());
        dependente.setStatus(StatusDependente.ATIVO);
    }

    private void validarElegibilidadeSalarioFamilia(LocalDate dataNascimento, Boolean elegivelSalarioFamilia) {
        if (Boolean.TRUE.equals(elegivelSalarioFamilia)
                && !dataNascimento.plusYears(15).isAfter(LocalDate.now(clock))) {
            throw new DependenteInvalidoException(
                    "A elegibilidade ao salário-família por idade é permitida somente até 14 anos."
            );
        }
    }

    private DependenteColaboradorResponse paraDependenteResponse(Dependente dependente) {
        return new DependenteColaboradorResponse(
                dependente.getId(),
                dependente.getNomeCompleto(),
                dependente.getCpf(),
                dependente.getDataNascimento(),
                java.time.Period.between(dependente.getDataNascimento(), LocalDate.now(clock)).getYears(),
                dependente.getGrauParentesco(),
                dependente.getIncideIrrf(),
                dependente.getElegivelSalarioFamilia()
        );
    }

    private ContratoTrabalho contratoAtivo(Long colaboradorId) {
        return contratoTrabalhoRepository.findFirstByColaboradorIdAndStatusOrderByIdDesc(colaboradorId, StatusContrato.ATIVO)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Contrato ativo"));
    }

    private boolean correspondeBusca(Colaborador colaborador, ContratoTrabalho contrato, String termo) {
        if (termo.isBlank()) {
            return true;
        }
        return colaborador.getNomeCompleto().toLowerCase(Locale.ROOT).contains(termo)
                || (colaborador.getEmailPessoal() != null
                        && colaborador.getEmailPessoal().toLowerCase(Locale.ROOT).contains(termo))
                || (contrato.getMatricula() != null && contrato.getMatricula().toLowerCase(Locale.ROOT).contains(termo));
    }

    private ColaboradorAtivoResumoResponse paraResumo(Colaborador colaborador, ContratoTrabalho contrato) {
        return new ColaboradorAtivoResumoResponse(
                colaborador.getId(),
                colaborador.getNomeCompleto(),
                mascararCpf(colaborador.getCpf()),
                colaborador.getEmailPessoal(),
                contrato.getMatricula(),
                contrato.getCargo().getTitulo(),
                contrato.getDepartamento().getNomeDepartamento(),
                colaborador.getFotoVersao()
        );
    }

    private ColaboradorAtivoDetalheResponse paraDetalhe(Colaborador colaborador, ContratoTrabalho contrato) {
        return new ColaboradorAtivoDetalheResponse(
                colaborador.getId(),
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
                paraContratoAtivo(contrato),
                colaborador.getFotoVersao()
        );
    }

    private ContratoAtivoResponse paraContratoAtivo(ContratoTrabalho contrato) {
        return new ContratoAtivoResponse(
                contrato.getId(),
                contrato.getMatricula(),
                contrato.getTipoContrato(),
                contrato.getDataAdmissao(),
                contrato.getDataTerminoPrevista(),
                contrato.getRemuneracaoAtual(),
                contrato.getClausulaAssecuratoria(),
                contrato.getCargo().getId(),
                contrato.getCargo().getTitulo(),
                contrato.getDepartamento().getId(),
                contrato.getDepartamento().getNomeDepartamento(),
                contrato.getJornadaTrabalho().getId(),
                contrato.getJornadaTrabalho().getDescricao(),
                rubricasAtivasDoContrato(contrato.getId())
        );
    }

    private HistoricoContratualResponse paraHistoricoContratual(
            AlteracaoContratual alteracao,
            List<ContratoRubrica> rubricasDoContrato
    ) {
        List<RubricaContratoAtivoResponse> rubricas = rubricasDoContrato.stream()
                .filter(rubrica -> estaVigenteNaData(rubrica, alteracao.getDataInicio()))
                .map(this::paraRubricaResponse)
                .sorted(Comparator.comparing(RubricaContratoAtivoResponse::descricao))
                .toList();
        return new HistoricoContratualResponse(
                alteracao.getId(),
                alteracao.getDataInicio(),
                alteracao.getDataFim(),
                alteracao.getMotivo(),
                alteracao.getTipoContrato(),
                alteracao.getDataTerminoPrevista(),
                alteracao.getRemuneracaoAtual(),
                alteracao.getClausulaAssecuratoria(),
                alteracao.getCargo().getId(),
                alteracao.getCargo().getTitulo(),
                alteracao.getDepartamento().getId(),
                alteracao.getDepartamento().getNomeDepartamento(),
                alteracao.getJornadaTrabalho().getId(),
                alteracao.getJornadaTrabalho().getDescricao(),
                rubricas
        );
    }

    private List<RubricaContratoAtivoResponse> rubricasAtivasDoContrato(Long contratoId) {
        return contratoRubricaRepository.findAllByContratoIdAndFimVigenciaIsNull(contratoId).stream()
                .map(this::paraRubricaResponse)
                .sorted(Comparator.comparing(RubricaContratoAtivoResponse::descricao))
                .toList();
    }

    private RubricaContratoAtivoResponse paraRubricaResponse(ContratoRubrica contratoRubrica) {
        return new RubricaContratoAtivoResponse(
                contratoRubrica.getRubrica().getId(),
                contratoRubrica.getRubrica().getDescricao()
        );
    }

    private boolean estaVigenteNaData(ContratoRubrica rubrica, LocalDate data) {
        return !rubrica.getInicioVigencia().isAfter(data)
                && (rubrica.getFimVigencia() == null || !rubrica.getFimVigencia().isBefore(data));
    }

    private Cargo buscarCargoAtivo(Long cargoId) {
        Cargo cargo = cargoRepository.findById(cargoId).orElseThrow(() -> new RecursoNaoEncontradoException("Cargo"));
        if (!Boolean.TRUE.equals(cargo.getAtivo())) {
            throw new AlteracaoContratualInvalidaException("O cargo informado está inativo.");
        }
        return cargo;
    }

    private JornadaTrabalho buscarJornadaAtiva(Long jornadaId) {
        JornadaTrabalho jornada = jornadaTrabalhoRepository.findById(jornadaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Jornada de trabalho"));
        if (!Boolean.TRUE.equals(jornada.getAtivo())) {
            throw new AlteracaoContratualInvalidaException("A jornada de trabalho informada está inativa.");
        }
        return jornada;
    }

    private List<Rubrica> buscarRubricasAtivas(List<Long> rubricaIds) {
        Set<Long> idsUnicos = new LinkedHashSet<>(rubricaIds);
        if (idsUnicos.size() != rubricaIds.size()) {
            throw new AlteracaoContratualInvalidaException("A lista de rubricas contém itens duplicados.");
        }
        List<Rubrica> rubricas = rubricaRepository.findAllById(idsUnicos);
        if (rubricas.size() != idsUnicos.size()) {
            throw new RecursoNaoEncontradoException("Rubrica");
        }
        if (rubricas.stream().anyMatch(rubrica -> !Boolean.TRUE.equals(rubrica.getAtivo()))) {
            throw new AlteracaoContratualInvalidaException("A lista de rubricas contém item inativo.");
        }
        return rubricas;
    }

    private void validarDatas(LocalDate dataVigencia, LocalDate dataTerminoPrevista, ContratoTrabalho contrato) {
        if (dataVigencia.isBefore(contrato.getDataAdmissao())) {
            throw new AlteracaoContratualInvalidaException(
                    "A vigência da alteração não pode ser anterior à admissão."
            );
        }
        if (dataTerminoPrevista != null && !dataTerminoPrevista.isAfter(dataVigencia)) {
            throw new AlteracaoContratualInvalidaException(
                    "A data de término prevista deve ser posterior ao início da nova vigência."
            );
        }
    }

    private void validarRemuneracao(Cargo cargo, BigDecimal remuneracao) {
        if (remuneracao.compareTo(cargo.getPisoSalarial()) < 0 || remuneracao.compareTo(cargo.getTetoSalarial()) > 0) {
            throw new AlteracaoContratualInvalidaException("A remuneração deve respeitar a faixa salarial do cargo.");
        }
    }

    private boolean houveAlteracaoContratual(
            ContratoTrabalho contrato,
            Cargo cargo,
            Departamento departamento,
            JornadaTrabalho jornada,
            List<Rubrica> novasRubricas,
            List<ContratoRubrica> rubricasVigentes,
            AtualizarContratoColaboradorRequest request
    ) {
        Set<Long> rubricasAtuais = rubricasVigentes.stream()
                .map(contratoRubrica -> contratoRubrica.getRubrica().getId())
                .collect(java.util.stream.Collectors.toSet());
        Set<Long> rubricasRecebidas = novasRubricas.stream().map(Rubrica::getId)
                .collect(java.util.stream.Collectors.toSet());
        return !contrato.getCargo().getId().equals(cargo.getId())
                || !contrato.getDepartamento().getId().equals(departamento.getId())
                || !contrato.getJornadaTrabalho().getId().equals(jornada.getId())
                || contrato.getTipoContrato() != request.tipoContrato()
                || !java.util.Objects.equals(contrato.getDataTerminoPrevista(), request.dataTerminoPrevista())
                || contrato.getRemuneracaoAtual().compareTo(request.remuneracaoAtual()) != 0
                || !java.util.Objects.equals(contrato.getClausulaAssecuratoria(), request.clausulaAssecuratoria())
                || !rubricasAtuais.equals(rubricasRecebidas);
    }

    private ContratoRubrica novaContratoRubrica(ContratoTrabalho contrato, Rubrica rubrica, LocalDate inicioVigencia) {
        ContratoRubrica contratoRubrica = new ContratoRubrica();
        contratoRubrica.setContrato(contrato);
        contratoRubrica.setRubrica(rubrica);
        contratoRubrica.setInicioVigencia(inicioVigencia);
        return contratoRubrica;
    }

    private DadosPessoaisSnapshot snapshot(Colaborador colaborador) {
        return new DadosPessoaisSnapshot(
                colaborador.getNomeCompleto(),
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
                colaborador.getUf()
        );
    }

    private DadosPessoaisSnapshot snapshotNormalizado(AtualizarDadosPessoaisColaboradorRequest request) {
        return new DadosPessoaisSnapshot(
                request.nomeCompleto().trim(),
                request.sexo(),
                request.estadoCivil(),
                normalizarOpcional(request.rg()),
                normalizarEmailPessoal(request.emailPessoal()),
                normalizarOpcional(request.telefone()),
                DocumentoNormalizador.apenasDigitos(request.cep()),
                request.logradouro().trim(),
                request.numero().trim(),
                normalizarOpcional(request.complemento()),
                request.bairro().trim(),
                request.cidade().trim(),
                DocumentoNormalizador.uf(request.uf())
        );
    }

    private void validarPermissaoParaAlteracaoContratual(
            ContratoTrabalho contrato,
            AtualizarContratoColaboradorRequest request
    ) {
        if (possuiPapel("GESTOR_RH")) {
            return;
        }
        boolean alterouItemPrivilegiado = !contrato.getCargo().getId().equals(request.cargoId())
                || !contrato.getDepartamento().getId().equals(request.departamentoId())
                || contrato.getRemuneracaoAtual().compareTo(request.remuneracaoAtual()) != 0;
        if (alterouItemPrivilegiado) {
            throw new AccessDeniedException(
                    "Somente Gestor de RH pode alterar cargo, departamento ou remuneração do colaborador."
            );
        }
    }

    private boolean possuiPapel(String papel) {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        return autenticacao != null && autenticacao.getAuthorities().stream()
                .anyMatch(authority -> ("ROLE_" + papel).equals(authority.getAuthority()));
    }

    private Map<String, String> camposAlterados(
            DadosPessoaisSnapshot anterior,
            DadosPessoaisSnapshot novosDados,
            boolean valoresAnteriores
    ) {
        Map<String, String> campos = new LinkedHashMap<>();
        adicionarSeAlterado(campos, "nomeCompleto", anterior.nomeCompleto(), novosDados.nomeCompleto(), valoresAnteriores);
        adicionarSeAlterado(campos, "sexo", anterior.sexo().name(), novosDados.sexo().name(), valoresAnteriores);
        adicionarSeAlterado(
                campos,
                "estadoCivil",
                anterior.estadoCivil().name(),
                novosDados.estadoCivil().name(),
                valoresAnteriores
        );
        adicionarSeAlterado(campos, "rg", anterior.rg(), novosDados.rg(), valoresAnteriores);
        adicionarSeAlterado(campos, "emailPessoal", anterior.emailPessoal(), novosDados.emailPessoal(), valoresAnteriores);
        adicionarSeAlterado(campos, "telefone", anterior.telefone(), novosDados.telefone(), valoresAnteriores);
        adicionarSeAlterado(campos, "cep", anterior.cep(), novosDados.cep(), valoresAnteriores);
        adicionarSeAlterado(campos, "logradouro", anterior.logradouro(), novosDados.logradouro(), valoresAnteriores);
        adicionarSeAlterado(campos, "numero", anterior.numero(), novosDados.numero(), valoresAnteriores);
        adicionarSeAlterado(campos, "complemento", anterior.complemento(), novosDados.complemento(), valoresAnteriores);
        adicionarSeAlterado(campos, "bairro", anterior.bairro(), novosDados.bairro(), valoresAnteriores);
        adicionarSeAlterado(campos, "cidade", anterior.cidade(), novosDados.cidade(), valoresAnteriores);
        adicionarSeAlterado(campos, "uf", anterior.uf(), novosDados.uf(), valoresAnteriores);
        return campos;
    }

    private void adicionarSeAlterado(
            Map<String, String> campos,
            String nome,
            String valorAnterior,
            String valorNovo,
            boolean valoresAnteriores
    ) {
        if (!java.util.Objects.equals(valorAnterior, valorNovo)) {
            campos.put(nome, valoresAnteriores ? valorAnterior : valorNovo);
        }
    }

    private String serializar(Map<String, String> campos) {
        return campos.entrySet().stream()
                .map(campo -> campoJson(campo.getKey(), campo.getValue()))
                .collect(java.util.stream.Collectors.joining(",", "{", "}"));
    }

    private String campoJson(String nome, String valor) {
        return "\"" + escaparJson(nome) + "\":" + (valor == null ? "null" : "\"" + escaparJson(valor) + "\"");
    }

    private String escaparJson(String valor) {
        StringBuilder resultado = new StringBuilder(valor.length() + 16);
        for (int indice = 0; indice < valor.length(); indice++) {
            char caractere = valor.charAt(indice);
            switch (caractere) {
                case '"' -> resultado.append("\\\"");
                case '\\' -> resultado.append("\\\\");
                case '\b' -> resultado.append("\\b");
                case '\f' -> resultado.append("\\f");
                case '\n' -> resultado.append("\\n");
                case '\r' -> resultado.append("\\r");
                case '\t' -> resultado.append("\\t");
                default -> {
                    if (caractere < 0x20) {
                        resultado.append(String.format("\\u%04x", (int) caractere));
                    } else {
                        resultado.append(caractere);
                    }
                }
            }
        }
        return resultado.toString();
    }

    private String normalizarOpcional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String mascararCpf(String cpf) {
        return "***.***.***-" + cpf.substring(Math.max(0, cpf.length() - 2));
    }

    private void validarEmailPessoalDisponivel(String emailPessoal, Long colaboradorId) {
        if (colaboradorRepository.existsByEmailPessoalAndIdNot(emailPessoal, colaboradorId)) {
            throw new EmailPessoalJaCadastradoException();
        }
    }

    private String normalizarEmailPessoal(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private void registrarCompensacaoDoPerfil(Long colaboradorId, String nomeAnterior, String emailPessoalAnterior) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != TransactionSynchronization.STATUS_COMMITTED) {
                    try {
                        identityProvisioningService.atualizarPerfilFuncionario(
                                colaboradorId,
                                nomeAnterior,
                                emailPessoalAnterior
                        );
                    } catch (RuntimeException exception) {
                        LOGGER.error(
                                "Não foi possível compensar a atualização do perfil no Keycloak ({})",
                                exception.getClass().getSimpleName()
                        );
                    }
                }
            }
        });
    }

    @Transactional(readOnly = true)
    public List<Variavel> listarVariaveisCalculoPorMatricula(String matricula) {

        ContratoTrabalho contrato = contratoTrabalhoRepository.findByMatricula(matricula)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Contrato de trabalho com a matrícula: " + matricula));

        Colaborador colaborador = contrato.getColaborador();

        List<Variavel> variaveis = new ArrayList<>();

        if (contrato.getRemuneracaoAtual() != null) {
            Variavel varSalario = new Variavel();
            varSalario.setNome("salarioBruto");
            //varSalario.setFlagRubrica(false);
            varSalario.setTipo(TipoVariavel.ENTRADA);
            varSalario.setFlagObrigatoria(true);
            variaveis.add(varSalario);
        }

        if (colaborador != null && colaborador.getDependentes() != null) {
            long qtdIrrf = colaborador.getDependentes().stream()
                    .filter(d -> Boolean.TRUE.equals(d.getIncideIrrf()))
                    .count();
            
            Variavel varIrrf = new Variavel();
            varIrrf.setNome("quantidadeDependentesIrrf");
            //varIrrf.setFlagRubrica(false);
            varIrrf.setTipo(TipoVariavel.ENTRADA);
            varIrrf.setFlagObrigatoria(false);
            variaveis.add(varIrrf);

            long qtdSalarioFamilia = colaborador.getDependentes().stream()
                    .filter(d -> Boolean.TRUE.equals(d.getElegivelSalarioFamilia()))
                    .count();

            Variavel varSalFam = new Variavel();
            varSalFam.setNome("quantidadeDependentesSalarioFamilia");
            //varSalFam.setFlagRubrica(false);
            varSalFam.setTipo(TipoVariavel.ENTRADA);
            varSalFam.setFlagObrigatoria(false);
            variaveis.add(varSalFam);
        }

        /*if (contrato.getClausulaAssecuratoria() != null) {
            Variavel varClausula = new Variavel();
            varClausula.setNome("clausulaAssecuratoria");
            varClausula.setFlagRubrica(false);
            varClausula.setTipo(TipoVariavel.ENTRADA);
            varClausula.setFlagObrigatoria(false);
            variaveis.add(varClausula);
        }*/

        return variaveis;
    }

    private record DadosPessoaisSnapshot(
            String nomeCompleto,
            Sexo sexo,
            EstadoCivil estadoCivil,
            String rg,
            String emailPessoal,
            String telefone,
            String cep,
            String logradouro,
            String numero,
            String complemento,
            String bairro,
            String cidade,
            String uf
    ) {
    }
}
