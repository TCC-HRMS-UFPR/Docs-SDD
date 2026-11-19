package br.ufpr.hrms.modulo.folha_pagamento.service;

import br.ufpr.hrms.exception.RecursoNaoEncontradoException;
import br.ufpr.hrms.modulo.auditoria.service.AuditoriaService;
import br.ufpr.hrms.modulo.colaboradores.model.ContratoTrabalho;
import br.ufpr.hrms.modulo.colaboradores.model.StatusContrato;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.EntradaColaboradorRequest;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.EntradaColaboradorResponse;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.FolhaPagamentoResponse;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.UploadDetalheResponse;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.UploadResponse;
import br.ufpr.hrms.modulo.folha_pagamento.exception.ConflitoFolhaPagamentoException;
import br.ufpr.hrms.modulo.folha_pagamento.exception.RegraFolhaPagamentoException;
import br.ufpr.hrms.modulo.folha_pagamento.model.Entrada;
import br.ufpr.hrms.modulo.folha_pagamento.model.EntradaColaborador;
import br.ufpr.hrms.modulo.folha_pagamento.model.FluxoCalculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.FolhaPagamento;
import br.ufpr.hrms.modulo.folha_pagamento.model.Mes;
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
import br.ufpr.hrms.modulo.folha_pagamento.repository.AssociacaoCalculoContratualRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.ContratoFolhaRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.EntradaColaboradorRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.EntradaContratualRepository;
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
    private final EntradaContratualRepository entradaContratualRepository;
    private final AssociacaoCalculoContratualRepository associacaoRepository;
    private final FolhaPagamentoRepository folhaPagamentoRepository;
    private final ContratoFolhaRepository contratoFolhaRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final AuditoriaService auditoriaService;

    public ProcessamentoFolhaService(
            CompetenciaService competenciaService,
            MotorService motorService,
            FluxoCalculoRepository fluxoCalculoRepository,
            VariavelRepository variavelRepository,
            UploadRepository uploadRepository,
            EntradaColaboradorRepository entradaColaboradorRepository,
            EntradaContratualRepository entradaContratualRepository,
            AssociacaoCalculoContratualRepository associacaoRepository,
            FolhaPagamentoRepository folhaPagamentoRepository,
            ContratoFolhaRepository contratoFolhaRepository,
            ApplicationEventPublisher eventPublisher,
            AuditoriaService auditoriaService
    ) {
        this.competenciaService = competenciaService;
        this.motorService = motorService;
        this.fluxoCalculoRepository = fluxoCalculoRepository;
        this.variavelRepository = variavelRepository;
        this.uploadRepository = uploadRepository;
        this.entradaColaboradorRepository = entradaColaboradorRepository;
        this.entradaContratualRepository = entradaContratualRepository;
        this.associacaoRepository = associacaoRepository;
        this.folhaPagamentoRepository = folhaPagamentoRepository;
        this.contratoFolhaRepository = contratoFolhaRepository;
        this.eventPublisher = eventPublisher;
        this.auditoriaService = auditoriaService;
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

        Map<String, ContratoTrabalho> contratos = resolverContratos(itens);
        Map<String, Variavel> variaveis = resolverVariaveis(nomeFluxo, itens);

        Upload upload = new Upload();
        upload.setHorario(OffsetDateTime.now(FUSO));
        upload.setIdentificadorResponsavel(auditoriaService.identificadorAtorAtual());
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
            eventPublisher.publishEvent(new UploadRegistradoEvent(upload.getId(), upload.getIdentificadorResponsavel()));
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
            ResultadoCalculo resultado = grafo.calcular(entradasDoContrato(entradaColaborador, entradasOpcionais));
            FolhaPagamento folha = new FolhaPagamento(entradaColaborador);
            resultado.valores().forEach((variavel, valor) ->
                    folha.adicionarValorCalculado(new ValorCalculado(variavel, valor)));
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
    public UploadDetalheResponse buscarUpload(Long idUpload) {
        Upload upload = uploadRepository.findById(idUpload)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Upload"));
        List<EntradaColaboradorResponse> entradas = entradaColaboradorRepository
                .findAllComEntradasByUploadId(idUpload).stream()
                .map(EntradaColaboradorResponse::de)
                .sorted(Comparator.comparing(EntradaColaboradorResponse::matricula))
                .toList();
        return new UploadDetalheResponse(UploadResponse.de(upload), entradas);
    }

    @Transactional(readOnly = true)
    public List<FolhaPagamentoResponse> listarFolhas(Long idUpload) {
        if (!uploadRepository.existsById(idUpload)) {
            throw new RecursoNaoEncontradoException("Upload");
        }
        return folhaPagamentoRepository.findAllComValoresByUploadId(idUpload).stream()
                .map(FolhaPagamentoResponse::de)
                .sorted(Comparator.comparing(FolhaPagamentoResponse::matricula))
                .toList();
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
            if (contrato.getStatus() != StatusContrato.ATIVO) {
                problemas.add("O contrato " + item.matricula() + " não está ativo.");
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
        return contratoFolhaRepository.findMatriculasPorStatus(StatusContrato.ATIVO).stream()
                .filter(matricula -> !matriculasNoUpload.contains(matricula))
                .toList();
    }

    private EntradasCalculo entradasDoContrato(EntradaColaborador entradaColaborador, Set<String> entradasOpcionais) {
        Map<String, BigDecimal> entradas = new HashMap<>();
        // Entrada opcional ausente vale 0; obrigatória ausente já foi barrada no upload.
        entradasOpcionais.forEach(nome -> entradas.put(nome, BigDecimal.ZERO));
        entradaColaborador.getEntradas()
                .forEach(entrada -> entradas.put(entrada.getVariavel().getNome(), entrada.getValor()));

        Long idContrato = entradaColaborador.getContrato().getId();
        Map<String, BigDecimal> contratuais = new HashMap<>();
        entradaContratualRepository.findAllByContratoIdAndHoraExclusaoIsNull(idContrato)
                .forEach(entrada -> contratuais.put(entrada.getVariavel().getNome(), entrada.getValor()));
        Set<String> habilitados = associacaoRepository.findAllByContratoIdAndHoraExclusaoIsNull(idContrato).stream()
                .map(associacao -> associacao.getCalculo().getNome())
                .collect(Collectors.toSet());
        return new EntradasCalculo(entradas, contratuais, habilitados);
    }
}
