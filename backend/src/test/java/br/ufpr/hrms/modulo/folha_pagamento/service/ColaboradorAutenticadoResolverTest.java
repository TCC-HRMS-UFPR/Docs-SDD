package br.ufpr.hrms.modulo.folha_pagamento.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.repository.ColaboradorRepository;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

// Com o token real, o nome padrão do Spring é o "sub" (UUID); o username fica em preferred_username.
@ExtendWith(MockitoExtension.class)
class ColaboradorAutenticadoResolverTest {

    private static final String SUB = "4b1f0c8e-6a51-4b0e-9d3c-2f1d7c9a0e11";

    @Mock
    private ColaboradorRepository colaboradorRepository;

    @InjectMocks
    private ColaboradorAutenticadoResolver resolver;

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void readsTheColaboradorFromThePreferredUsernameClaimOfTheToken() {
        Colaborador colaborador = new Colaborador("Maria de Souza", "11144477735", java.time.LocalDate.of(1995, 6, 15),
                br.ufpr.hrms.modulo.colaboradores.model.Sexo.FEMININO,
                br.ufpr.hrms.modulo.colaboradores.model.EstadoCivil.SOLTEIRO,
                "01001000", "Praça da Sé", "100", null, "Sé", "São Paulo", "SP");
        when(colaboradorRepository.findById(7L)).thenReturn(Optional.of(colaborador));
        autenticarComToken(Map.of("sub", SUB, "preferred_username", "colaborador-7"));

        assertThat(resolver.colaboradorAutenticado()).isSameAs(colaborador);
    }

    @Test
    void refusesUsersOutsideTheColaboradorConventionAndTokensWithoutUsername() {
        for (Map<String, Object> claims : java.util.List.<Map<String, Object>>of(
                Map.of("sub", SUB, "preferred_username", "usuario_gestor_rh"),
                Map.of("sub", SUB, "preferred_username", "colaborador-abc"),
                Map.of("sub", SUB))) {
            autenticarComToken(claims);
            assertThatThrownBy(() -> resolver.colaboradorAutenticado())
                    .as(claims.toString())
                    .isInstanceOf(AccessDeniedException.class);
        }
    }

    @Test
    void refusesAColaboradorUsernameWithoutAMatchingColaborador() {
        when(colaboradorRepository.findById(99L)).thenReturn(Optional.empty());
        autenticarComToken(Map.of("sub", SUB, "preferred_username", "colaborador-99"));

        assertThatThrownBy(() -> resolver.colaboradorAutenticado()).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void refusesAnonymousRequests() {
        assertThatThrownBy(() -> resolver.colaboradorAutenticado()).isInstanceOf(AccessDeniedException.class);
    }

    private static void autenticarComToken(Map<String, Object> claims) {
        Jwt jwt = new Jwt("token", Instant.now(), Instant.now().plusSeconds(300), Map.of("alg", "RS256"), claims);
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, java.util.List.of()));
    }
}
