package br.ufpr.hrms.modulo.folha_pagamento.service;

import br.ufpr.hrms.exception.RecursoNaoEncontradoException;
import br.ufpr.hrms.modulo.auditoria.service.AuditoriaService;
import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.model.ContratoTrabalho;
import br.ufpr.hrms.modulo.colaboradores.model.StatusContrato;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.EntradaColaboradorRequest;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.EntradaColaboradorResponse;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.FolhaPagamentoResponse;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.MinhaCompetenciaResponse;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.UploadDetalheResponse;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.UploadResponse;
import br.ufpr.hrms.modulo.folha_pagamento.exception.ConflitoFolhaPagamentoException;
import br.ufpr.hrms.modulo.folha_pagamento.exception.RegraFolhaPagamentoException;
import br.ufpr.hrms.modulo.folha_pagamento.model.Entrada;
import br.ufpr.hrms.modulo.folha_pagamento.model.EntradaColaborador;
import br.ufpr.hrms.modulo.folha_pagamento.model.EntradaContratual;
import br.ufpr.hrms.modulo.folha_pagamento.model.FluxoCalculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.FolhaPagamento;
import br.ufpr.hrms.modulo.folha_pagamento.model.Mes;
import br.ufpr.hrms.modulo.folha_pagamento.model.StatusCompetencia;
import br.ufpr.hrms.modulo.folha_pagamento.model.StatusCompetenciaFluxoCalculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.StatusUpload;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoCompetencia;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel;
import br.ufpr.hrms.modulo.folha_pagamento.model.Upload;
import br.ufpr.hrms.modulo.folha_pagamento.model.ValorCalculado;
import br.ufpr.hrms.modulo.folha_pagamento.model.Variavel;
import br.ufpr.hrms.modulo.folha_pagamento.motor.EntradasCalculo;
import br.ufpr.hrms.modulo.folha_pagamento.motor.GrafoCalculo;
import br.ufpr.hrms.modulo.folha_pagamento.motor.NoCalculo;
import br.ufpr.hrms.modulo.folha_pagamento.motor.ResultadoCalculo;
import br.ufpr.hrms.modulo.folha_pagamento.repository.ContratoFolhaRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.EntradaColaboradorRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.FluxoCalculoRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.FolhaPagamentoRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.UploadRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.VariavelRepository;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Upload + cálculo. Chama CompetenciaService (status/totais) e MotorService (DAG), nunca o contrário.
@Service
public class ProcessamentoFolhaService {

    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private final CompetenciaService competenciaService;
    private final MotorService motorService;
    private final FluxoCalculoRepository fluxoCalculoRepository;
    private final VariavelRepository variavelRepository;
    private final UploadRepository uploadRepository;
    private final EntradaColaboradorRepository entradaColaboradorRepository;
    private final FolhaPagamentoRepository folhaPagamentoRepository;
    private final ContratoFolhaRepository contratoFolhaRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final AuditoriaService auditoriaService;
    private final ColaboradorAutenticadoResolver colaboradorAutenticadoResolver;

    public ProcessamentoFolhaService(
            CompetenciaService competenciaService,
            MotorService motorService,
            FluxoCalculoRepository fluxoCalculoRepository,
            VariavelRepository variavelRepository,
            UploadRepository uploadRepository,
            EntradaColaboradorRepository entradaColaboradorRepository,
            FolhaPagamentoRepository folhaPagamentoRepository,
            ContratoFolhaRepository contratoFolhaRepository,
            ApplicationEventPublisher eventPublisher,
            AuditoriaService auditoriaService,
            ColaboradorAutenticadoResolver colaboradorAutenticadoResolver
    ) {
        this.competenciaService = competenciaService;
        this.motorService = motorService;
        this.fluxoCalculoRepository = fluxoCalculoRepository;
        this.variavelRepository = variavelRepository;
        this.uploadRepository = uploadRepository;
        this.entradaColaboradorRepository = entradaColaboradorRepository;
        this.folhaPagamentoRepository = folhaPagamentoRepository;
        this.contratoFolhaRepository = contratoFolhaRepository;
        this.eventPublisher = eventPublisher;
        this.auditoriaService = auditoriaService;
        this.colaboradorAutenticadoResolver = colaboradorAutenticadoResolver;
    }

    // Três níveis de erro:
    // 1. Pré-condições (fluxo, competência, upload em andamento): recusa, nada é gravado.
    // 2. Referências que não podem ser gravadas (matrícula/variável inexistente, repetidas): recusa, nada é gravado.
    // 3. Conteúdo inválido (tipo da variável, contrato inativo, obrigatória ausente): gravado como FALHO.
    // Válido: gravado CALCULANDO e calculado em segundo plano após o commit.
    @Transactional
    public UploadResponse registrarUpload(
            String nomeFluxo, Integer ano, Mes mes, TipoCompetencia tipo, List<EntradaColaboradorRequest> itens
    ) {
        // Primeiro: quem não é colaborador não envia upload (403).
        Colaborador colaboradorAutenticado = colaboradorAutenticadoResolver.colaboradorAutenticado();
        FluxoCalculo fluxo = fluxoCalculoRepository.findById(nomeFluxo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Fluxo de cálculo"));
        if (!Boolean.TRUE.equals(fluxo.getFlagHabilitado())) {
            throw new ConflitoFolhaPagamentoException("O fluxo " + nomeFluxo + " está desabilitado.");
        }
        StatusCompetenciaFluxoCalculo status = competenciaService.buscarStatus(nomeFluxo, ano, mes, tipo);
        if (!status.aceitaUploads()) {
            throw new ConflitoFolhaPagamentoException("A competência está " + status.getStatus()
                    + " e não aceita uploads.");
        }
        if (uploadRepository.existsByStatusCompetenciaFluxoCalculoIdAndStatus(status.getId(), StatusUpload.CALCULANDO)) {
            throw new ConflitoFolhaPagamentoException("Já há um upload em cálculo nesta competência.");
        }
        if (itens == null || itens.isEmpty()) {
            throw new RegraFolhaPagamentoException("O upload não tem colaboradores.");
        }

        validarFormatoValores(itens);
        Map<String, ContratoTrabalho> contratos = resolverContratos(itens);
        Map<String, Variavel> variaveis = resolverVariaveis(nomeFluxo, itens);

        Upload upload = new Upload();
        upload.setHorario(OffsetDateTime.now(FUSO));
        upload.setColaboradorResponsavel(colaboradorAutenticado);
        upload.setStatusCompetenciaFluxoCalculo(status);
        for (EntradaColaboradorRequest item : itens) {
            EntradaColaborador entradaColaborador = new EntradaColaborador();
            entradaColaborador.setUpload(upload);
            entradaColaborador.setContrato(contratos.get(item.matricula()));
            item.entradas().forEach((nome, valor) -> {
                Entrada entrada = new Entrada();
                entrada.setEntradaColaborador(entradaColaborador);
                entrada.setVariavel(variaveis.get(nome));
                entrada.setValor(valor);
                entradaColaborador.getEntradas().add(entrada);
            });
            upload.getEntradasColaborador().add(entradaColaborador);
        }
        upload.setListaContratosAusentes(contratosAtivosAusentes(contratos.keySet()));
        upload = uploadRepository.save(upload);
        status.selecionarNovoUpload(upload);

        List<String> problemas = validarConteudo(nomeFluxo, itens, contratos, variaveis);
        if (problemas.isEmpty()) {
            eventPublisher.publishEvent(new UploadRegistradoEvent(upload.getId()));
        } else {
            upload.falhar(String.join(" ", problemas));
            competenciaService.registrarFalha(upload);
        }
        auditoriaService.registrar("REGISTRAR_UPLOAD", "Upload", upload.getId());
        return UploadResponse.de(upload);
    }

    // Chamado em segundo plano; qualquer exceção desfaz todas as folhas (ExecutorCalculoUpload marca FALHO).
    @Transactional
    public void calcularUpload(Long idUpload) {
        Upload upload = uploadRepository.findById(idUpload)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Upload"));
        if (upload.getStatus() != StatusUpload.CALCULANDO) {
            return;
        }
        GrafoCalculo grafo = motorService.montarGrafo(
                upload.getStatusCompetenciaFluxoCalculo().getFluxoCalculo().getNome());
        Set<String> entradasOpcionais = grafo.getOrdemCalculo().stream()
                .filter(no -> no.getTipo() == TipoVariavel.ENTRADA)
                .filter(no -> !Boolean.TRUE.equals(no.getVariavel().getFlagObrigatoria()))
                .map(NoCalculo::getNome)
                .collect(Collectors.toSet());

        for (EntradaColaborador entradaColaborador : entradaColaboradorRepository.findAllComEntradasByUploadId(idUpload)) {
            ContratoTrabalho contrato = entradaColaborador.getContrato();
            // Configuração lida do próprio contrato; por nome para casar com os nós do grafo.
            Map<String, EntradaContratual> contratuais = new HashMap<>();
            contrato.getEntradasContratuaisAtivas()
                    .forEach(entrada -> contratuais.put(entrada.getVariavel().getNome(), entrada));

            ResultadoCalculo resultado = grafo.calcular(
                    entradasDoContrato(entradaColaborador, contrato, contratuais, entradasOpcionais));
            FolhaPagamento folha = new FolhaPagamento(entradaColaborador);
            // CONTRATUAL guarda a linha de onde o valor veio; nas demais o vínculo fica nulo.
            resultado.valores().forEach((variavel, valor) -> folha.adicionarValorCalculado(new ValorCalculado(
                    variavel, valor,
                    variavel.getTipo() == TipoVariavel.CONTRATUAL ? contratuais.get(variavel.getNome()) : null)));
            folhaPagamentoRepository.save(folha);
        }
        upload.concluirCalculo();
        competenciaService.registrarCalculoConcluido(upload);
        auditoriaService.registrar("CALCULAR_UPLOAD", "Upload", idUpload);
    }

    // Transação própria, depois do rollback do cálculo.
    @Transactional
    public void registrarFalhaCalculo(Long idUpload, String mensagem) {
        Upload upload = uploadRepository.findById(idUpload)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Upload"));
        if (upload.getStatus() != StatusUpload.CALCULANDO) {
            return;
        }
        upload.falhar(mensagem);
        competenciaService.registrarFalha(upload);
        auditoriaService.registrar("FALHA_CALCULO_UPLOAD", "Upload", idUpload);
    }

    @Transactional(readOnly = true)
    public List<UploadResponse> listarUploads(String nomeFluxo, Integer ano, Mes mes, TipoCompetencia tipo) {
        StatusCompetenciaFluxoCalculo status = competenciaService.buscarStatus(nomeFluxo, ano, mes, tipo);
        return uploadRepository.findAllByStatusCompetenciaFluxoCalculoIdOrderByHorarioDesc(status.getId()).stream()
                .map(UploadResponse::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public UploadDetalheResponse buscarUpload(
            String nomeFluxo, Integer ano, Mes mes, TipoCompetencia tipo, Long idUpload
    ) {
        Upload upload = uploadDaCompetencia(nomeFluxo, ano, mes, tipo, idUpload);
        List<EntradaColaboradorResponse> entradas = entradaColaboradorRepository
                .findAllComEntradasByUploadId(idUpload).stream()
                .map(EntradaColaboradorResponse::de)
                .sorted(Comparator.comparing(EntradaColaboradorResponse::matricula))
                .toList();
        return new UploadDetalheResponse(UploadResponse.de(upload), entradas);
    }

    @Transactional(readOnly = true)
    public List<FolhaPagamentoResponse> listarFolhas(
            String nomeFluxo, Integer ano, Mes mes, TipoCompetencia tipo, Long idUpload
    ) {
        uploadDaCompetencia(nomeFluxo, ano, mes, tipo, idUpload);
        return paraResposta(folhaPagamentoRepository.findAllComValoresByUploadId(idUpload));
    }

    @Transactional(readOnly = true)
    public FolhaPagamentoResponse buscarFolha(
            String nomeFluxo, Integer ano, Mes mes, TipoCompetencia tipo, Long idUpload, String matricula
    ) {
        return listarFolhas(nomeFluxo, ano, mes, tipo, idUpload).stream()
                .filter(folha -> folha.matricula().equals(matricula))
                .findFirst()
                .orElseThrow(() -> new RecursoNaoEncontradoException("Folha da matrícula " + matricula));
    }

    // --- Folhas do próprio usuário: só do upload selecionado de competência PUBLICADA ---

    @Transactional(readOnly = true)
    public List<MinhaCompetenciaResponse> listarMinhasCompetencias() {
        Colaborador colaborador = colaboradorAutenticadoResolver.colaboradorAutenticado();
        return folhaPagamentoRepository.findCompetenciasPublicadas(
                        FluxoCalculo.FOLHA_PAGAMENTO, StatusCompetencia.PUBLICADA, colaborador.getId()).stream()
                .map(competencia -> new MinhaCompetenciaResponse(competencia.getAno(), competencia.getMes()))
                .sorted(Comparator.comparing(MinhaCompetenciaResponse::ano)
                        .thenComparing(MinhaCompetenciaResponse::mes).reversed())
                .toList();
    }

    // Um item por contrato do colaborador; 404 se a competência não está publicada para ele.
    @Transactional(readOnly = true)
    public List<FolhaPagamentoResponse> buscarMinhasFolhas(Integer ano, Mes mes) {
        Colaborador colaborador = colaboradorAutenticadoResolver.colaboradorAutenticado();
        List<FolhaPagamento> folhas = folhaPagamentoRepository.findAllPublicadasDoColaborador(
                FluxoCalculo.FOLHA_PAGAMENTO, StatusCompetencia.PUBLICADA, ano, mes, TipoCompetencia.ORDINARIA,
                colaborador.getId());
        if (folhas.isEmpty()) {
            throw new RecursoNaoEncontradoException("Folha publicada da competência");
        }
        return paraResposta(folhas);
    }

    // O upload precisa ser da competência e do fluxo do caminho; senão, 404.
    private Upload uploadDaCompetencia(
            String nomeFluxo, Integer ano, Mes mes, TipoCompetencia tipo, Long idUpload
    ) {
        StatusCompetenciaFluxoCalculo status = competenciaService.buscarStatus(nomeFluxo, ano, mes, tipo);
        return uploadRepository.findById(idUpload)
                .filter(upload -> upload.getStatusCompetenciaFluxoCalculo().getId().equals(status.getId()))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Upload"));
    }

    private static List<FolhaPagamentoResponse> paraResposta(List<FolhaPagamento> folhas) {
        return folhas.stream()
                .map(FolhaPagamentoResponse::de)
                .sorted(Comparator.comparing(FolhaPagamentoResponse::matricula))
                .toList();
    }

    // Repete a validação do DTO para chamadas fora do controller: valor não negativo e com até 2 casas
    // (a coluna guarda 2 casas; mais que isso seria arredondado em silêncio).
    private void validarFormatoValores(List<EntradaColaboradorRequest> itens) {
        List<String> invalidos = new ArrayList<>();
        for (EntradaColaboradorRequest item : itens) {
            item.entradas().forEach((nome, valor) -> {
                if (valor == null || valor.signum() < 0 || valor.stripTrailingZeros().scale() > 2) {
                    invalidos.add(item.matricula() + "/" + nome);
                }
            });
        }
        if (!invalidos.isEmpty()) {
            throw new RegraFolhaPagamentoException("Valores ausentes, negativos ou com mais de 2 casas decimais: "
                    + String.join(", ", invalidos) + ".");
        }
    }

    private Map<String, ContratoTrabalho> resolverContratos(List<EntradaColaboradorRequest> itens) {
        Set<String> matriculas = new HashSet<>();
        Set<String> repetidas = new LinkedHashSet<>();
        itens.forEach(item -> {
            if (!matriculas.add(item.matricula())) {
                repetidas.add(item.matricula());
            }
        });
        if (!repetidas.isEmpty()) {
            throw new RegraFolhaPagamentoException("Matrículas repetidas no upload: " + String.join(", ", repetidas) + ".");
        }
        Map<String, ContratoTrabalho> contratos = contratoFolhaRepository.findAllByMatriculaIn(matriculas).stream()
                .collect(Collectors.toMap(ContratoTrabalho::getMatricula, Function.identity()));
        List<String> desconhecidas = matriculas.stream().filter(matricula -> !contratos.containsKey(matricula))
                .sorted().toList();
        if (!desconhecidas.isEmpty()) {
            throw new RegraFolhaPagamentoException("Matrículas não encontradas: " + String.join(", ", desconhecidas) + ".");
        }
        return contratos;
    }

    private Map<String, Variavel> resolverVariaveis(String nomeFluxo, List<EntradaColaboradorRequest> itens) {
        Map<String, Variavel> variaveis = variavelRepository.findAtivasPorFluxo(nomeFluxo).stream()
                .collect(Collectors.toMap(Variavel::getNome, Function.identity()));
        Set<String> desconhecidas = itens.stream()
                .flatMap(item -> item.entradas().keySet().stream())
                .filter(nome -> !variaveis.containsKey(nome))
                .collect(Collectors.toCollection(java.util.TreeSet::new));
        if (!desconhecidas.isEmpty()) {
            throw new RegraFolhaPagamentoException("Variáveis não encontradas no fluxo: "
                    + String.join(", ", desconhecidas) + ".");
        }
        return variaveis;
    }

    private List<String> validarConteudo(
            String nomeFluxo,
            List<EntradaColaboradorRequest> itens,
            Map<String, ContratoTrabalho> contratos,
            Map<String, Variavel> variaveis
    ) {
        List<String> problemas = new ArrayList<>();
        List<String> obrigatorias = variaveis.values().stream()
                .filter(variavel -> variavel.getTipo() == TipoVariavel.ENTRADA)
                .filter(variavel -> Boolean.TRUE.equals(variavel.getFlagObrigatoria()))
                .map(Variavel::getNome)
                .sorted()
                .toList();
        Set<String> naoEntrada = new java.util.TreeSet<>();
        for (EntradaColaboradorRequest item : itens) {
            ContratoTrabalho contrato = contratos.get(item.matricula());
            if (!StatusContrato.COM_FOLHA.contains(contrato.getStatus())) {
                problemas.add("O contrato " + item.matricula() + " não recebe folha (situação "
                        + contrato.getStatus() + ").");
            }
            item.entradas().keySet().stream()
                    .filter(nome -> variaveis.get(nome).getTipo() != TipoVariavel.ENTRADA)
                    .forEach(naoEntrada::add);
            List<String> ausentes = obrigatorias.stream()
                    .filter(nome -> !item.entradas().containsKey(nome))
                    .toList();
            if (!ausentes.isEmpty()) {
                problemas.add("A matrícula " + item.matricula() + " não tem as entradas obrigatórias: "
                        + String.join(", ", ausentes) + ".");
            }
        }
        if (!naoEntrada.isEmpty()) {
            problemas.add(0, "Só variáveis ENTRADA podem vir no upload (fluxo " + nomeFluxo + "): "
                    + String.join(", ", naoEntrada) + ".");
        }
        return problemas;
    }

    private List<String> contratosAtivosAusentes(Set<String> matriculasNoUpload) {
        return contratoFolhaRepository.findMatriculasPorStatus(StatusContrato.COM_FOLHA).stream()
                .filter(matricula -> !matriculasNoUpload.contains(matricula))
                .toList();
    }

    private EntradasCalculo entradasDoContrato(
            EntradaColaborador entradaColaborador,
            ContratoTrabalho contrato,
            Map<String, EntradaContratual> contratuais,
            Set<String> entradasOpcionais
    ) {
        Map<String, BigDecimal> entradas = new HashMap<>();
        // Entrada opcional ausente vale 0; obrigatória ausente já foi barrada no upload.
        entradasOpcionais.forEach(nome -> entradas.put(nome, BigDecimal.ZERO));
        entradaColaborador.getEntradas()
                .forEach(entrada -> entradas.put(entrada.getVariavel().getNome(), entrada.getValor()));

        Map<String, BigDecimal> valoresContratuais = new HashMap<>();
        contratuais.forEach((nome, entrada) -> valoresContratuais.put(nome, entrada.getValor()));
        // Só é usada se o fluxo tiver a variável REMUNERACAO; nunca falta (coluna obrigatória).
        valoresContratuais.put(Variavel.NOME_REMUNERACAO, contrato.getRemuneracaoAtual());
        Set<String> habilitados = contrato.getAssociacoesCalculoContratualAtivas().stream()
                .map(associacao -> associacao.getCalculo().getNome())
                .collect(Collectors.toSet());
        return new EntradasCalculo(entradas, valoresContratuais, habilitados);
    }
}
