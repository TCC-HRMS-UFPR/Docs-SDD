package br.ufpr.hrms.modulo.assistente;

import static br.ufpr.hrms.modulo.assistente.AssistenteDtos.*;
import br.ufpr.hrms.modulo.colaboradores.model.ContratoTrabalho;
import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;
import br.ufpr.hrms.modulo.colaboradores.model.StatusContrato;
import br.ufpr.hrms.modulo.colaboradores.repository.ContratoTrabalhoRepository;
import br.ufpr.hrms.modulo.folha_pagamento.model.Calculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.FluxoCalculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.Variavel;
import br.ufpr.hrms.modulo.folha_pagamento.repository.AssociacaoCalculoContratualRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.EntradaContratualRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.VariavelRepository;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Monta o catálogo do assistente a partir da configuração ativa do motor da folha. */
@Service
public class ContextoAssistenteService {
    static final int LIMITE_VARIAVEIS = 100;
    private final ContratoTrabalhoRepository contratos;
    private final VariavelRepository variaveisFolha;
    private final EntradaContratualRepository entradasContratuais;
    private final AssociacaoCalculoContratualRepository associacoes;
    public ContextoAssistenteService(ContratoTrabalhoRepository contratos, VariavelRepository variaveisFolha,
            EntradaContratualRepository entradasContratuais, AssociacaoCalculoContratualRepository associacoes) {
        this.contratos = contratos; this.variaveisFolha = variaveisFolha;
        this.entradasContratuais = entradasContratuais; this.associacoes = associacoes;
    }

    @PreAuthorize("hasAnyRole('FUNCIONARIO_RH', 'GESTOR_RH')")
    @Transactional(readOnly = true)
    public Catalogo resolver(Contexto contexto) {
        ContratoTrabalho contrato = null;
        Map<Long, BigDecimal> valores = Map.of();
        Set<Long> habilitados = Set.of();
        if (contexto.contratoId() != null) {
            // RH vê qualquer contrato ativo de colaborador ativo; os demais perfis param no @PreAuthorize.
            contrato = contratos.findById(contexto.contratoId()).filter(c -> c.getStatus() == StatusContrato.ATIVO
                    && c.getColaborador().getStatus() == StatusColaborador.ATIVO)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contrato ativo não encontrado."));
            valores = entradasContratuais.findAllByContratoIdAndHoraExclusaoIsNull(contrato.getId())
                    .stream().collect(Collectors.toMap(e -> e.getVariavel().getId(), e -> e.getValor(), (a, b) -> b));
            habilitados = associacoes.findAllByContratoIdAndHoraExclusaoIsNull(contrato.getId())
                    .stream().map(a -> a.getCalculo().getId()).collect(Collectors.toSet());
        }
        var ativas = variaveisFolha.findAtivasPorFluxo(FluxoCalculo.FOLHA_PAGAMENTO);
        if (ativas.size() > LIMITE_VARIAVEIS)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O motor tem variáveis demais para o assistente.");
        String alvo = contexto.variavelAlvo();
        if (alvo != null && ativas.stream().noneMatch(v -> v.getNome().equals(alvo) && v instanceof Calculo))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A variável alvo deve ser um cálculo ativo do motor.");
        var catalogo = new ArrayList<VariavelCatalogo>();
        for (Variavel v : ativas) catalogo.add(variavel(v, contrato, valores, habilitados));
        // O id do contrato não vai para o provedor.
        return new Catalogo(alvo, contrato != null, List.copyOf(catalogo));
    }

    // Mesma regra do motor: CONTRATUAL vale com entrada no contrato (REMUNERACAO vem do contrato);
    // CALCULO_CONTRATUAL só se associado ao contrato.
    private static VariavelCatalogo variavel(Variavel v, ContratoTrabalho contrato, Map<Long, BigDecimal> valores,
            Set<Long> habilitados) {
        String expressao = v instanceof Calculo calculo ? calculo.getExpressao() : null;
        String rubrica = v.getTipoRubrica() == null ? null : v.getTipoRubrica().name();
        if (contrato == null) return new VariavelCatalogo(v.getNome(), v.getTipo().name(), rubrica, expressao, null, null);
        BigDecimal valor = null;
        boolean aplicavel = true;
        switch (v.getTipo()) {
            case CONTRATUAL -> {
                valor = v.ehRemuneracao() ? contrato.getRemuneracaoAtual() : valores.get(v.getId());
                aplicavel = valor != null;
            }
            case CALCULO_CONTRATUAL -> aplicavel = habilitados.contains(v.getId());
            default -> { }
        }
        return new VariavelCatalogo(v.getNome(), v.getTipo().name(), rubrica, expressao, valor, aplicavel);
    }
}
