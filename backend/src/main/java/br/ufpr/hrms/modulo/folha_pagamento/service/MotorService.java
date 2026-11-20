package br.ufpr.hrms.modulo.folha_pagamento.service;

import br.ufpr.hrms.exception.RecursoNaoEncontradoException;
import br.ufpr.hrms.modulo.auditoria.service.AuditoriaService;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.FluxoCalculoResponse;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.VariavelRequest;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.VariavelResponse;
import br.ufpr.hrms.modulo.folha_pagamento.exception.ConflitoFolhaPagamentoException;
import br.ufpr.hrms.modulo.folha_pagamento.exception.RegraFolhaPagamentoException;
import br.ufpr.hrms.modulo.folha_pagamento.model.Calculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.FluxoCalculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel;
import br.ufpr.hrms.modulo.folha_pagamento.model.Variavel;
import br.ufpr.hrms.modulo.folha_pagamento.motor.GrafoCalculo;
import br.ufpr.hrms.modulo.folha_pagamento.motor.NoCalculo;
import br.ufpr.hrms.modulo.folha_pagamento.repository.AssociacaoCalculoContratualRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.EntradaContratualRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.FluxoCalculoRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.VariavelRepository;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Ciclo de vida de Variavel/Calculo. Toda mudança é validada montando o DAG candidato antes de salvar;
// erros do motor (MotorCalculoException) sobem como estão. Não chama outros services.
@Service
public class MotorService {

    private static final String ENTIDADE_AUDITORIA = "Variavel";
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private final VariavelRepository variavelRepository;
    private final FluxoCalculoRepository fluxoCalculoRepository;
    private final EntradaContratualRepository entradaContratualRepository;
    private final AssociacaoCalculoContratualRepository associacaoRepository;
    private final AuditoriaService auditoriaService;

    public MotorService(
            VariavelRepository variavelRepository,
            FluxoCalculoRepository fluxoCalculoRepository,
            EntradaContratualRepository entradaContratualRepository,
            AssociacaoCalculoContratualRepository associacaoRepository,
            AuditoriaService auditoriaService
    ) {
        this.variavelRepository = variavelRepository;
        this.fluxoCalculoRepository = fluxoCalculoRepository;
        this.entradaContratualRepository = entradaContratualRepository;
        this.associacaoRepository = associacaoRepository;
        this.auditoriaService = auditoriaService;
    }

    // Fluxos são criados no setup; a API só os lê.
    @Transactional(readOnly = true)
    public List<FluxoCalculoResponse> listarFluxos() {
        return fluxoCalculoRepository.findAll().stream()
                .map(FluxoCalculoResponse::de)
                .sorted(Comparator.comparing(FluxoCalculoResponse::nome))
                .toList();
    }

    @Transactional(readOnly = true)
    public FluxoCalculoResponse consultarFluxo(String nomeFluxo) {
        return FluxoCalculoResponse.de(buscarFluxo(nomeFluxo));
    }

    @Transactional(readOnly = true)
    public List<VariavelResponse> listar(String nomeFluxo) {
        return listar(nomeFluxo, null);
    }

    // tipo null = todos os tipos.
    @Transactional(readOnly = true)
    public List<VariavelResponse> listar(String nomeFluxo, TipoVariavel tipo) {
        buscarFluxo(nomeFluxo);
        return variavelRepository.findAtivasPorFluxo(nomeFluxo).stream()
                .filter(variavel -> tipo == null || variavel.getTipo() == tipo)
                .sorted(Comparator.comparing(Variavel::getNome))
                .map(VariavelResponse::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public VariavelResponse buscar(String nomeFluxo, Long id) {
        return VariavelResponse.de(buscarVariavel(nomeFluxo, id));
    }

    @Transactional
    public VariavelResponse criar(String nomeFluxo, VariavelRequest request) {
        FluxoCalculo fluxo = buscarFluxo(nomeFluxo);
        validarCampos(request);
        if (variavelRepository.existsAtivaComNome(nomeFluxo, request.nome())) {
            throw new ConflitoFolhaPagamentoException("Já existe uma variável " + request.nome() + " no fluxo.");
        }
        // A subclasse é escolhida pelo tipo: só tipos calculados têm expressão.
        Variavel nova = ehTipoCalculado(request.tipo()) ? new Calculo() : new Variavel();
        nova.setFluxoCalculo(fluxo);
        aplicar(request, nova);

        List<Variavel> candidatas = new ArrayList<>(variavelRepository.findAtivasPorFluxo(nomeFluxo));
        candidatas.add(nova);
        validarConfiguracao(candidatas);

        nova = variavelRepository.save(nova);
        auditoriaService.registrar("CRIAR_VARIAVEL", ENTIDADE_AUDITORIA, nova.getId());
        return VariavelResponse.de(nova);
    }

    @Transactional
    public VariavelResponse atualizar(String nomeFluxo, Long id, VariavelRequest request) {
        Variavel existente = buscarVariavel(nomeFluxo, id);
        validarCampos(request);

        // JPA não troca a subclasse de uma linha: Variavel <-> Calculo exige excluir e recriar.
        if (ehTipoCalculado(existente.getTipo()) != ehTipoCalculado(request.tipo())) {
            throw new RegraFolhaPagamentoException("Não é possível trocar entre tipo calculado e não calculado; "
                    + "exclua e recrie a variável.");
        }
        if (existente.getTipo() != request.tipo() && possuiVinculos(existente)) {
            throw new ConflitoFolhaPagamentoException("O tipo de " + existente.getNome()
                    + " não pode mudar: a variável já tem uploads, entradas contratuais ou associações.");
        }
        String nomeAntigo = existente.getNome();
        boolean renomeia = !nomeAntigo.equals(request.nome());
        // Renomear para REMUNERACAO faria entradas contratuais existentes serem ignoradas.
        if (renomeia && (existente.ehRemuneracao() || Variavel.NOME_REMUNERACAO.equals(request.nome()))) {
            throw new RegraFolhaPagamentoException(Variavel.NOME_REMUNERACAO
                    + " é reservada: não pode ser renomeada nem dada a outra variável por renomeação.");
        }
        if (renomeia && variavelRepository.existsAtivaComNome(nomeFluxo, request.nome())) {
            throw new ConflitoFolhaPagamentoException("Já existe uma variável " + request.nome() + " no fluxo.");
        }

        // Entidades gerenciadas: alterações só vão ao banco no commit, e um erro de validação faz rollback.
        List<Variavel> todas = variavelRepository.findAtivasPorFluxo(nomeFluxo);
        aplicar(request, existente);
        List<Calculo> dependentesRenomeados = propagarRenomeacao(todas, existente, nomeAntigo, request.nome(), renomeia);
        validarConfiguracao(todas);

        auditoriaService.registrar("ATUALIZAR_VARIAVEL", ENTIDADE_AUDITORIA, existente.getId());
        dependentesRenomeados.forEach(dependente ->
                auditoriaService.registrar("RENOMEAR_REFERENCIA", ENTIDADE_AUDITORIA, dependente.getId()));
        return VariavelResponse.de(existente);
    }

    // Exclusão lógica: recusa se outra expressão ativa referencia a variável. Entradas contratuais e
    // associações saem junto, no mesmo instante; uploads e folhas antigos seguem apontando para as linhas.
    @Transactional
    public void excluir(String nomeFluxo, Long id) {
        Variavel existente = buscarVariavel(nomeFluxo, id);
        if (existente.ehRemuneracao()) {
            throw new RegraFolhaPagamentoException(Variavel.NOME_REMUNERACAO + " é reservada e não pode ser excluída.");
        }
        GrafoCalculo grafo = GrafoCalculo.construir(variavelRepository.findAtivasPorFluxo(nomeFluxo));
        Set<NoCalculo> dependentes = grafo.getDependentesDiretos(existente.getNome());
        if (!dependentes.isEmpty()) {
            throw new ConflitoFolhaPagamentoException("A variável " + existente.getNome() + " é usada por: "
                    + dependentes.stream().map(NoCalculo::getNome).sorted().collect(Collectors.joining(", ")) + ".");
        }
        OffsetDateTime agora = OffsetDateTime.now(FUSO);
        entradaContratualRepository.excluirPorVariavel(id, agora);
        if (existente instanceof Calculo) {
            associacaoRepository.excluirPorCalculo(id, agora);
        }
        existente.excluir(agora);
        auditoriaService.registrar("EXCLUIR_VARIAVEL", ENTIDADE_AUDITORIA, id);
    }

    @Transactional
    public VariavelResponse alternarObrigatoriedade(String nomeFluxo, Long id) {
        Variavel existente = buscarVariavel(nomeFluxo, id);
        try {
            existente.switchFlagObrigatoria();
        } catch (IllegalStateException excecao) {
            throw new RegraFolhaPagamentoException(excecao.getMessage());
        }
        auditoriaService.registrar("ALTERNAR_OBRIGATORIEDADE", ENTIDADE_AUDITORIA, id);
        return VariavelResponse.de(existente);
    }

    // --- Uso por outros services (entidades, na transação do chamador) ---

    public GrafoCalculo montarGrafo(String nomeFluxo) {
        return GrafoCalculo.construir(variavelRepository.findAtivasPorFluxo(nomeFluxo));
    }

    private void validarCampos(VariavelRequest request) {
        if (!Variavel.PADRAO_NOME.matcher(request.nome()).matches()) {
            throw new RegraFolhaPagamentoException("O nome " + request.nome()
                    + " deve estar em MAIUSCULAS_COM_UNDERLINE e começar por letra.");
        }
        if (Variavel.NOME_REMUNERACAO.equals(request.nome()) && request.tipo() != TipoVariavel.CONTRATUAL) {
            throw new RegraFolhaPagamentoException(Variavel.NOME_REMUNERACAO + " é reservada e deve ser CONTRATUAL.");
        }
        boolean temExpressao = request.expressao() != null && !request.expressao().isBlank();
        if (ehTipoCalculado(request.tipo()) && !temExpressao) {
            throw new RegraFolhaPagamentoException("Variáveis do tipo " + request.tipo() + " exigem expressão.");
        }
        if (!ehTipoCalculado(request.tipo()) && temExpressao) {
            throw new RegraFolhaPagamentoException("Variáveis do tipo " + request.tipo() + " não têm expressão.");
        }
        if (Boolean.TRUE.equals(request.flagObrigatoria()) && request.tipo() != TipoVariavel.ENTRADA) {
            throw new RegraFolhaPagamentoException("Só variáveis do tipo ENTRADA podem ser obrigatórias.");
        }
    }

    // Referências (#NOME), ciclos e sintaxe; depois uma avaliação de teste contra resultados não numéricos.
    private void validarConfiguracao(List<Variavel> variaveis) {
        GrafoCalculo.construir(variaveis).validarAvaliacao();
    }

    private void aplicar(VariavelRequest request, Variavel variavel) {
        variavel.setNome(request.nome());
        variavel.setTipo(request.tipo());
        variavel.setTipoRubrica(request.tipoRubrica());
        variavel.setFlagObrigatoria(Boolean.TRUE.equals(request.flagObrigatoria()));
        if (variavel instanceof Calculo calculo) {
            calculo.setExpressao(request.expressao().trim());
        }
    }

    // Reescreve #NOME_ANTIGO nas expressões dependentes; seguro porque a lista de permissão não aceita textos.
    private List<Calculo> propagarRenomeacao(
            List<Variavel> todas, Variavel renomeada, String nomeAntigo, String nomeNovo, boolean renomeia
    ) {
        List<Calculo> alterados = new ArrayList<>();
        if (!renomeia) {
            return alterados;
        }
        Pattern referencia = Pattern.compile("#" + Pattern.quote(nomeAntigo) + "(?![A-Za-z0-9_])");
        String substituto = Matcher.quoteReplacement("#" + nomeNovo);
        for (Variavel variavel : todas) {
            if (variavel != renomeada && variavel instanceof Calculo calculo) {
                String reescrita = referencia.matcher(calculo.getExpressao()).replaceAll(substituto);
                if (!reescrita.equals(calculo.getExpressao())) {
                    calculo.setExpressao(reescrita);
                    alterados.add(calculo);
                }
            }
        }
        return alterados;
    }

    private boolean possuiVinculos(Variavel variavel) {
        return variavelRepository.estahEmUsoPorUpload(variavel.getId())
                || entradaContratualRepository.existsByVariavelIdAndHoraExclusaoIsNull(variavel.getId())
                || associacaoRepository.existsByCalculoIdAndHoraExclusaoIsNull(variavel.getId());
    }

    private Variavel buscarVariavel(String nomeFluxo, Long id) {
        buscarFluxo(nomeFluxo);
        return variavelRepository.findAtivaPorId(id, nomeFluxo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Variável"));
    }

    private FluxoCalculo buscarFluxo(String nomeFluxo) {
        return fluxoCalculoRepository.findById(nomeFluxo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Fluxo de cálculo"));
    }

    private static boolean ehTipoCalculado(TipoVariavel tipo) {
        return tipo == TipoVariavel.CALCULO || tipo == TipoVariavel.CALCULO_CONTRATUAL;
    }
}
