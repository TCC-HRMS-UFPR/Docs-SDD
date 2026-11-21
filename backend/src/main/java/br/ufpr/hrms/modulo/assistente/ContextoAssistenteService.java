package br.ufpr.hrms.modulo.assistente;

import static br.ufpr.hrms.modulo.assistente.AssistenteDtos.*;
import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;
import br.ufpr.hrms.modulo.colaboradores.model.StatusContrato;
import br.ufpr.hrms.modulo.colaboradores.repository.ContratoTrabalhoRepository;
import br.ufpr.hrms.modulo.folha_pagamento.model.Calculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.FluxoCalculo;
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

@Service
public class ContextoAssistenteService {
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
    public Contexto resolver(Contexto contexto) {
        if (contexto.origem() != Origem.SERVIDOR) {
            if (contexto.contratoId() != null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Um contrato real exige contexto do servidor.");
            return contexto;
        }
        var variaveis = new ArrayList<Variavel>();
        // Entradas e cálculos do navegador permanecem rascunhos; nunca promovidos a dados oficiais.
        contexto.variaveis().stream().filter(v -> v.tipo() != TipoVariavel.CONTRATUAL && !v.id().equals("salario_base"))
                .forEach(v -> variaveis.add(new Variavel(v.id(), v.tipo(), v.expressao(), null)));
        var catalogo = new ArrayList<RubricaContexto>();
        if (contexto.contratoId() != null) {
            // Política existente: RH consulta todos os colaboradores ativos; outros perfis são negados.
            var contrato = contratos.findById(contexto.contratoId()).filter(c -> c.getStatus() == StatusContrato.ATIVO
                    && c.getColaborador().getStatus() == StatusColaborador.ATIVO)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contrato ativo não encontrado."));
            var rubricas = rubricasAtivas();
            variaveis.add(new Variavel("salario_base", TipoVariavel.CONTRATUAL, "", contrato.getRemuneracaoAtual()));
            // Mesma regra do motor: CONTRATUAL só com entrada no contrato; CALCULO_CONTRATUAL só se associado.
            Map<Long, BigDecimal> valores = entradasContratuais.findAllByContratoIdAndHoraExclusaoIsNull(contrato.getId())
                    .stream().collect(Collectors.toMap(e -> e.getVariavel().getId(), e -> e.getValor(), (a, b) -> b));
            Set<Long> habilitados = associacoes.findAllByContratoIdAndHoraExclusaoIsNull(contrato.getId())
                    .stream().map(a -> a.getCalculo().getId()).collect(Collectors.toSet());
            rubricas.stream().filter(r -> switch (r.getTipo()) {
                case CONTRATUAL -> valores.containsKey(r.getId());
                case CALCULO_CONTRATUAL -> habilitados.contains(r.getId());
                default -> true;
            }).forEach(r -> catalogo.add(rubrica(r, valores.get(r.getId()))));
        } else {
            rubricasAtivas().forEach(r -> catalogo.add(rubrica(r, null)));
        }
        if (variaveis.size() > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Catálogo excede o limite de variáveis.");
        // O ID contratual é necessário apenas para autorização local, não é enviado ao provedor.
        return new Contexto(Origem.SERVIDOR, null, contexto.variavelAlvo(), variaveis, catalogo);
    }

    // Rubricas são as variáveis ativas do fluxo da folha com tipoRubrica preenchido.
    private List<br.ufpr.hrms.modulo.folha_pagamento.model.Variavel> rubricasAtivas() {
        var rubricas = variaveisFolha.findAtivasPorFluxo(FluxoCalculo.FOLHA_PAGAMENTO).stream()
                .filter(br.ufpr.hrms.modulo.folha_pagamento.model.Variavel::ehRubrica).toList();
        if (rubricas.size() > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Catálogo excede o limite de rubricas.");
        return rubricas;
    }

    private static RubricaContexto rubrica(br.ufpr.hrms.modulo.folha_pagamento.model.Variavel r, BigDecimal valorAplicado) {
        var expressao = r instanceof Calculo calculo ? Objects.requireNonNullElse(calculo.getExpressao(), "") : "";
        return new RubricaContexto("rubrica_" + r.getId(), r.getNome(), r.getTipoRubrica().name(),
                r.getTipo().name(), expressao, null, valorAplicado);
    }
}
