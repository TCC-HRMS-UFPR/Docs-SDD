package br.ufpr.hrms.modulo.folha_pagamento.service;

import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.repository.ColaboradorRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

// Colaborador do usuário logado, pela convenção da admissão: username do Keycloak = "colaborador-{id}"
// (claim preferred_username do token). Usuários fora dessa convenção não são colaboradores: 403.
@Component
public class ColaboradorAutenticadoResolver {

    public static final String PREFIXO_USERNAME = "colaborador-";

    private final ColaboradorRepository colaboradorRepository;

    public ColaboradorAutenticadoResolver(ColaboradorRepository colaboradorRepository) {
        this.colaboradorRepository = colaboradorRepository;
    }

    public Colaborador colaboradorAutenticado() {
        String username = usernameAutenticado();
        if (username == null || !username.startsWith(PREFIXO_USERNAME)) {
            throw new AccessDeniedException("Só colaboradores podem executar esta operação.");
        }
        long id;
        try {
            id = Long.parseLong(username.substring(PREFIXO_USERNAME.length()));
        } catch (NumberFormatException excecao) {
            throw new AccessDeniedException("Só colaboradores podem executar esta operação.");
        }
        return colaboradorRepository.findById(id)
                .orElseThrow(() -> new AccessDeniedException("Colaborador do usuário logado não encontrado."));
    }

    // Com JWT, o nome padrão do Spring é o "sub" (UUID); o username fica em preferred_username.
    private String usernameAutenticado() {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao == null || !autenticacao.isAuthenticated()) {
            return null;
        }
        if (autenticacao instanceof JwtAuthenticationToken jwt) {
            return jwt.getToken().getClaimAsString("preferred_username");
        }
        return autenticacao.getName();
    }
}
