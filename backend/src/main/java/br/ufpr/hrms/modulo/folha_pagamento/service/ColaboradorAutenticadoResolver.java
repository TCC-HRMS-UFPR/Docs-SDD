package br.ufpr.hrms.modulo.folha_pagamento.service;

import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.repository.ColaboradorRepository;
import br.ufpr.hrms.modulo.colaboradores.service.VinculoIdentidadeService;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.transaction.UnexpectedRollbackException;

// Colaborador do usuário logado, pelo id da conta no Keycloak (claim "sub") gravado em Colaborador.identidadeId.
// Conta ainda sem vínculo (as do seed "demo"): o username "colaborador-{id}" só é aceito se esse colaborador
// estiver ATIVO e sem conta vinculada; o vínculo é gravado nesse primeiro acesso e vale dali em diante.
// Qualquer outro caso é 403.
@Component
public class ColaboradorAutenticadoResolver {

    public static final String PREFIXO_USERNAME = "colaborador-";

    private final ColaboradorRepository colaboradorRepository;
    private final VinculoIdentidadeService vinculoIdentidadeService;

    public ColaboradorAutenticadoResolver(
            ColaboradorRepository colaboradorRepository,
            VinculoIdentidadeService vinculoIdentidadeService
    ) {
        this.colaboradorRepository = colaboradorRepository;
        this.vinculoIdentidadeService = vinculoIdentidadeService;
    }

    public Colaborador colaboradorAutenticado() {
        Jwt token = tokenAutenticado();
        String sub = token == null ? null : token.getSubject();
        if (sub == null || sub.isBlank()) {
            throw naoColaborador();
        }
        Optional<Colaborador> vinculado = colaboradorRepository.findByIdentidadeId(sub);
        if (vinculado.isPresent()) {
            return vinculado.get();
        }
        Long id = idPeloUsername(token.getClaimAsString("preferred_username"));
        if (id == null || !vincular(id, sub)) {
            throw naoColaborador();
        }
        return colaboradorRepository.findByIdentidadeId(sub).orElseThrow(ColaboradorAutenticadoResolver::naoColaborador);
    }

    private boolean vincular(Long id, String sub) {
        try {
            return vinculoIdentidadeService.vincularSeAusente(id, sub);
        } catch (DataIntegrityViolationException | UnexpectedRollbackException excecao) {
            // Outro login gravou o mesmo vínculo ao mesmo tempo; a próxima requisição acha pelo "sub".
            return false;
        }
    }

    private static Long idPeloUsername(String username) {
        if (username == null || !username.startsWith(PREFIXO_USERNAME)) {
            return null;
        }
        try {
            return Long.parseLong(username.substring(PREFIXO_USERNAME.length()));
        } catch (NumberFormatException excecao) {
            return null;
        }
    }

    private static Jwt tokenAutenticado() {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao instanceof JwtAuthenticationToken jwt && jwt.isAuthenticated()) {
            return jwt.getToken();
        }
        return null;
    }

    private static AccessDeniedException naoColaborador() {
        return new AccessDeniedException("Só colaboradores podem executar esta operação.");
    }
}
