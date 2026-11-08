package br.ufpr.hrms.modulo.assistente;

import static br.ufpr.hrms.modulo.assistente.AssistenteDtos.*;
import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;
import br.ufpr.hrms.modulo.colaboradores.model.StatusContrato;
import br.ufpr.hrms.modulo.colaboradores.repository.ContratoTrabalhoRepository;
import br.ufpr.hrms.modulo.folha_de_pagamento.repository.ContratoRubricaRepository;
import br.ufpr.hrms.modulo.folha_de_pagamento.repository.RubricaRepository;
import java.util.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ContextoAssistenteService {
    private final ContratoTrabalhoRepository contratos;
    private final RubricaRepository rubricas;
    private final ContratoRubricaRepository vinculos;
    public ContextoAssistenteService(ContratoTrabalhoRepository contratos, RubricaRepository rubricas,
            ContratoRubricaRepository vinculos) {
        this.contratos = contratos; this.rubricas = rubricas; this.vinculos = vinculos;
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
            variaveis.add(new Variavel("salario_base", TipoVariavel.CONTRATUAL, "", contrato.getRemuneracaoAtual()));
            var ativos = vinculos.findAllByContratoId(contexto.contratoId());
            if (ativos.size() > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seleção excede o limite de rubricas.");
            var hoje = java.time.LocalDate.now(java.time.ZoneId.of("America/Sao_Paulo"));
            ativos.stream().filter(v -> !v.getInicioVigencia().isAfter(hoje)
                    && (v.getFimVigencia() == null || !v.getFimVigencia().isBefore(hoje)))
                    .filter(v -> Boolean.TRUE.equals(v.getRubrica().getAtivo())).forEach(v -> {
                        var r = v.getRubrica();
                        catalogo.add(new RubricaContexto("rubrica_" + r.getId(), r.getDescricao(),
                                r.getTipo().name(), r.getTipoValor().name(), Objects.requireNonNullElse(r.getFormulaCustomizada(), ""),
                                r.getValorFixo() != null ? r.getValorFixo() : r.getPercentualSobreSalarioBase(), v.getValorAplicado()));
                    });
        } else {
            var pagina = rubricas.findAll(PageRequest.of(0, 100));
            if (pagina.getTotalElements() > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Catálogo excede o limite de rubricas.");
            pagina.stream().filter(r -> Boolean.TRUE.equals(r.getAtivo())).forEach(r -> catalogo.add(
                    new RubricaContexto("rubrica_" + r.getId(), r.getDescricao(), r.getTipo().name(),
                            r.getTipoValor().name(),
                            Objects.requireNonNullElse(r.getFormulaCustomizada(), ""),
                            r.getValorFixo() != null ? r.getValorFixo() : r.getPercentualSobreSalarioBase(), null)));
        }
        if (variaveis.size() > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Catálogo excede o limite de variáveis.");
        // O ID contratual é necessário apenas para autorização local, não é enviado ao provedor.
        return new Contexto(Origem.SERVIDOR, null, contexto.variavelAlvo(), variaveis, catalogo);
    }
}
