package br.ufpr.hrms.modulo.colaboradores.service;

import br.ufpr.hrms.exception.RecursoNaoEncontradoException;
import br.ufpr.hrms.modulo.auditoria.service.AuditoriaService;
import br.ufpr.hrms.modulo.colaboradores.DTO.AssociacaoCalculoContratualRequest;
import br.ufpr.hrms.modulo.colaboradores.DTO.AssociacaoCalculoContratualResponse;
import br.ufpr.hrms.modulo.colaboradores.DTO.ConfiguracaoFolhaContratoResponse;
import br.ufpr.hrms.modulo.colaboradores.DTO.EntradaContratualRequest;
import br.ufpr.hrms.modulo.colaboradores.DTO.EntradaContratualResponse;
import br.ufpr.hrms.modulo.colaboradores.DTO.ValorEntradaContratualRequest;
import br.ufpr.hrms.modulo.colaboradores.model.ContratoTrabalho;
import br.ufpr.hrms.modulo.colaboradores.model.StatusContrato;
import br.ufpr.hrms.modulo.colaboradores.repository.ContratoTrabalhoRepository;
import br.ufpr.hrms.modulo.folha_pagamento.exception.ConflitoFolhaPagamentoException;
import br.ufpr.hrms.modulo.folha_pagamento.exception.RegraFolhaPagamentoException;
import br.ufpr.hrms.modulo.folha_pagamento.model.AssociacaoCalculoContratual;
import br.ufpr.hrms.modulo.folha_pagamento.model.Calculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.EntradaContratual;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel;
import br.ufpr.hrms.modulo.folha_pagamento.model.Variavel;
import br.ufpr.hrms.modulo.folha_pagamento.repository.AssociacaoCalculoContratualRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.CalculoRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.EntradaContratualRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.VariavelRepository;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Ciclo de vida da configuração da folha de cada contrato: valores das variáveis CONTRATUAL (EntradaContratual)
// e cálculos CALCULO_CONTRATUAL habilitados (AssociacaoCalculoContratual). As variáveis em si são da folha
// (MotorService). Nada é apagado: exclusão e encerramento preenchem horaExclusao.
@Service
public class ConfiguracaoFolhaContratoService {

    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private final ContratoTrabalhoRepository contratoTrabalhoRepository;
    private final VariavelRepository variavelRepository;
    private final CalculoRepository calculoRepository;
    private final EntradaContratualRepository entradaContratualRepository;
    private final AssociacaoCalculoContratualRepository associacaoRepository;
    private final AuditoriaService auditoriaService;

    public ConfiguracaoFolhaContratoService(
            ContratoTrabalhoRepository contratoTrabalhoRepository,
            VariavelRepository variavelRepository,
            CalculoRepository calculoRepository,
            EntradaContratualRepository entradaContratualRepository,
            AssociacaoCalculoContratualRepository associacaoRepository,
            AuditoriaService auditoriaService
    ) {
        this.contratoTrabalhoRepository = contratoTrabalhoRepository;
        this.variavelRepository = variavelRepository;
        this.calculoRepository = calculoRepository;
        this.entradaContratualRepository = entradaContratualRepository;
        this.associacaoRepository = associacaoRepository;
        this.auditoriaService = auditoriaService;
    }

    // A API usa o id do colaborador (padrão do módulo); o contrato é o vigente, que recebe folha.
    @Transactional(readOnly = true)
    public String matriculaDoContratoVigente(Long idColaborador) {
        return contratoTrabalhoRepository
                .findFirstByColaboradorIdAndStatusInOrderByIdDesc(idColaborador, StatusContrato.COM_FOLHA)
                .map(ContratoTrabalho::getMatricula)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Contrato vigente do colaborador"));
    }

    @Transactional(readOnly = true)
    public ConfiguracaoFolhaContratoResponse buscar(String matricula) {
        ContratoTrabalho contrato = buscarContrato(matricula);
        return new ConfiguracaoFolhaContratoResponse(
                matricula,
                contrato.getEntradasContratuaisAtivas().stream()
                        .map(EntradaContratualResponse::de)
                        .sorted(Comparator.comparing(EntradaContratualResponse::nomeVariavel))
                        .toList(),
                contrato.getAssociacoesCalculoContratualAtivas().stream()
                        .map(AssociacaoCalculoContratualResponse::de)
                        .sorted(Comparator.comparing(AssociacaoCalculoContratualResponse::nomeCalculo))
                        .toList());
    }

    @Transactional
    public EntradaContratualResponse adicionarEntrada(String matricula, EntradaContratualRequest request) {
        ContratoTrabalho contrato = buscarContratoEditavel(matricula);
        Variavel variavel = variavelRepository.findById(request.idVariavel())
                .filter(Variavel::estahAtiva)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Variável"));
        if (variavel.getTipo() != TipoVariavel.CONTRATUAL) {
            throw new ConflitoFolhaPagamentoException("Só variáveis CONTRATUAL recebem valor por contrato.");
        }
        if (variavel.ehRemuneracao()) {
            throw new RegraFolhaPagamentoException(Variavel.NOME_REMUNERACAO
                    + " vem da remuneração do contrato; altere-a pelo contrato.");
        }
        if (entradaContratualRepository.existsByContratoIdAndVariavelIdAndHoraExclusaoIsNull(
                contrato.getId(), variavel.getId())) {
            throw new ConflitoFolhaPagamentoException("O contrato já tem valor para " + variavel.getNome()
                    + "; altere o valor existente.");
        }
        EntradaContratual entrada = novaEntrada(contrato, variavel, request.valor());
        auditoriaService.registrar("ADICIONAR_ENTRADA_CONTRATUAL", "EntradaContratual", entrada.getId());
        return EntradaContratualResponse.de(entrada);
    }

    // Linha já usada em alguma folha: fica como histórico (excluída) e nasce uma nova com o valor novo.
    // Nunca usada: o valor é alterado na própria linha.
    @Transactional
    public EntradaContratualResponse alterarValorEntrada(
            String matricula, Long idEntrada, ValorEntradaContratualRequest request
    ) {
        ContratoTrabalho contrato = buscarContratoEditavel(matricula);
        EntradaContratual atual = buscarEntradaAtiva(contrato, idEntrada);
        if (!entradaContratualRepository.foiUsadaEmCalculo(atual.getId())) {
            atual.setValor(request.valor());
            auditoriaService.registrar("ALTERAR_ENTRADA_CONTRATUAL", "EntradaContratual", atual.getId());
            return EntradaContratualResponse.de(atual);
        }
        atual.setHoraExclusao(OffsetDateTime.now(FUSO));
        // Flush antes do insert: o índice parcial só aceita uma linha ativa por (contrato, variável).
        entradaContratualRepository.saveAndFlush(atual);
        EntradaContratual nova = novaEntrada(contrato, atual.getVariavel(), request.valor());
        auditoriaService.registrar("SUBSTITUIR_ENTRADA_CONTRATUAL", "EntradaContratual", nova.getId());
        return EntradaContratualResponse.de(nova);
    }

    @Transactional
    public void excluirEntrada(String matricula, Long idEntrada) {
        ContratoTrabalho contrato = buscarContratoEditavel(matricula);
        EntradaContratual entrada = buscarEntradaAtiva(contrato, idEntrada);
        entrada.setHoraExclusao(OffsetDateTime.now(FUSO));
        auditoriaService.registrar("EXCLUIR_ENTRADA_CONTRATUAL", "EntradaContratual", idEntrada);
    }

    @Transactional
    public AssociacaoCalculoContratualResponse adicionarAssociacao(
            String matricula, AssociacaoCalculoContratualRequest request
    ) {
        ContratoTrabalho contrato = buscarContratoEditavel(matricula);
        Calculo calculo = calculoRepository.findById(request.idCalculo())
                .filter(Variavel::estahAtiva)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cálculo"));
        if (calculo.getTipo() != TipoVariavel.CALCULO_CONTRATUAL) {
            throw new ConflitoFolhaPagamentoException("Só cálculos CALCULO_CONTRATUAL são associados a contratos.");
        }
        if (associacaoRepository.existsByContratoIdAndCalculoIdAndHoraExclusaoIsNull(contrato.getId(), calculo.getId())) {
            throw new ConflitoFolhaPagamentoException("O cálculo " + calculo.getNome() + " já está associado ao contrato.");
        }
        AssociacaoCalculoContratual associacao = new AssociacaoCalculoContratual();
        associacao.setContrato(contrato);
        associacao.setCalculo(calculo);
        associacao = associacaoRepository.save(associacao);
        contrato.getAssociacoesCalculoContratual().add(associacao);
        auditoriaService.registrar("ADICIONAR_ASSOCIACAO_CALCULO", "AssociacaoCalculoContratual", associacao.getId());
        return AssociacaoCalculoContratualResponse.de(associacao);
    }

    @Transactional
    public void excluirAssociacao(String matricula, Long idAssociacao) {
        ContratoTrabalho contrato = buscarContratoEditavel(matricula);
        AssociacaoCalculoContratual associacao = contrato.getAssociacoesCalculoContratualAtivas().stream()
                .filter(candidata -> candidata.getId().equals(idAssociacao))
                .findFirst()
                .orElseThrow(() -> new RecursoNaoEncontradoException("Associação de cálculo"));
        associacao.setHoraExclusao(OffsetDateTime.now(FUSO));
        auditoriaService.registrar("EXCLUIR_ASSOCIACAO_CALCULO", "AssociacaoCalculoContratual", idAssociacao);
    }

    // Uso por outros services, na transação deles. Nenhum fluxo encerra contratos hoje: o desligamento
    // ficou fora do escopo do TCC (limitação registrada). Fica pronto para quando esse fluxo existir.
    public void encerrarConfiguracao(ContratoTrabalho contrato) {
        OffsetDateTime agora = OffsetDateTime.now(FUSO);
        contrato.getEntradasContratuaisAtivas().forEach(entrada -> entrada.setHoraExclusao(agora));
        contrato.getAssociacoesCalculoContratualAtivas().forEach(associacao -> associacao.setHoraExclusao(agora));
        auditoriaService.registrar("ENCERRAR_CONFIGURACAO_FOLHA", "ContratoTrabalho", contrato.getId());
    }

    private EntradaContratual novaEntrada(ContratoTrabalho contrato, Variavel variavel, BigDecimal valor) {
        EntradaContratual entrada = new EntradaContratual();
        entrada.setContrato(contrato);
        entrada.setVariavel(variavel);
        entrada.setValor(valor);
        entrada = entradaContratualRepository.save(entrada);
        contrato.getEntradasContratuais().add(entrada);
        return entrada;
    }

    private EntradaContratual buscarEntradaAtiva(ContratoTrabalho contrato, Long idEntrada) {
        return contrato.getEntradasContratuaisAtivas().stream()
                .filter(entrada -> entrada.getId().equals(idEntrada))
                .findFirst()
                .orElseThrow(() -> new RecursoNaoEncontradoException("Entrada contratual"));
    }

    private ContratoTrabalho buscarContrato(String matricula) {
        return contratoTrabalhoRepository.findByMatricula(matricula)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Contrato de trabalho"));
    }

    // Contrato encerrado ou cancelado não recebe nova configuração.
    private ContratoTrabalho buscarContratoEditavel(String matricula) {
        ContratoTrabalho contrato = buscarContrato(matricula);
        if (contrato.getStatus() == StatusContrato.ENCERRADO || contrato.getStatus() == StatusContrato.CANCELADO) {
            throw new ConflitoFolhaPagamentoException("O contrato " + matricula + " está " + contrato.getStatus()
                    + " e não aceita mudanças na configuração da folha.");
        }
        return contrato;
    }
}
