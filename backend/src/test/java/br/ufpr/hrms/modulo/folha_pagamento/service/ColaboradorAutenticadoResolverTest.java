package br.ufpr.hrms.modulo.folha_pagamento.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.model.EstadoCivil;
import br.ufpr.hrms.modulo.colaboradores.model.Sexo;
import br.ufpr.hrms.modulo.colaboradores.repository.ColaboradorRepository;
import br.ufpr.hrms.modulo.colaboradores.service.VinculoIdentidadeService;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

@ExtendWith(MockitoExtension.class)
class ColaboradorAutenticadoResolverTest {

    private static final String SUB = "4b1f0c8e-6a51-4b0e-9d3c-2f1d7c9a0e11";

    @Mock
    private ColaboradorRepository colaboradorRepository;

    @Mock
    private VinculoIdentidadeService vinculoIdentidadeService;

    @InjectMocks
    private ColaboradorAutenticadoResolver resolver;

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void resolvesTheColaboradorByTheSubOfTheTokenAndIgnoresTheUsername() {
        Colaborador colaborador = colaborador();
        when(colaboradorRepository.findByIdentidadeId(SUB)).thenReturn(Optional.of(colaborador));
        // Username de outro colaborador: com vínculo pelo "sub", o texto do username não decide nada.
        autenticarComToken(Map.of("sub", SUB, "preferred_username", "colaborador-99"));

        assertThat(resolver.colaboradorAutenticado()).isSameAs(colaborador);
        verify(vinculoIdentidadeService, never()).vincularSeAusente(any(), anyString());
    }

    @Test
    void linksAnUnlinkedSeedAccountOnTheFirstAccessThroughTheUsername() {
        Colaborador colaborador = colaborador();
        when(colaboradorRepository.findByIdentidadeId(SUB))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(colaborador));
        when(vinculoIdentidadeService.vincularSeAusente(7L, SUB)).thenReturn(true);
        autenticarComToken(Map.of("sub", SUB, "preferred_username", "colaborador-7"));

        assertThat(resolver.colaboradorAutenticado()).isSameAs(colaborador);
        verify(vinculoIdentidadeService).vincularSeAusente(7L, SUB);
    }

    @Test
    void refusesASubWithoutColaboradorWhenTheUsernameBelongsToAnotherLinkedOrInactiveColaborador() {
        // Ex.: conta antiga "colaborador-7" de antes de um reset, e o colaborador 7 já tem outra conta vinculada
        // (ou não está ativo). O UPDATE condicional não vincula e o acesso é negado.
        when(colaboradorRepository.findByIdentidadeId(SUB)).thenReturn(Optional.empty());
        when(vinculoIdentidadeService.vincularSeAusente(7L, SUB)).thenReturn(false);
        autenticarComToken(Map.of("sub", SUB, "preferred_username", "colaborador-7"));

        assertThatThrownBy(() -> resolver.colaboradorAutenticado()).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void refusesUnlinkedUsersOutsideTheColaboradorConventionAndTokensWithoutUsername() {
        when(colaboradorRepository.findByIdentidadeId(SUB)).thenReturn(Optional.empty());
        for (Map<String, Object> claims : List.<Map<String, Object>>of(
                Map.of("sub", SUB, "preferred_username", "usuario_gestor_rh"),
                Map.of("sub", SUB, "preferred_username", "colaborador-abc"),
                Map.of("sub", SUB))) {
            autenticarComToken(claims);
            assertThatThrownBy(() -> resolver.colaboradorAutenticado())
                    .as(claims.toString())
                    .isInstanceOf(AccessDeniedException.class);
        }
        verify(vinculoIdentidadeService, never()).vincularSeAusente(any(), anyString());
    }

    @Test
    void refusesAnonymousRequestsAndAuthenticationsWithoutJwt() {
        assertThatThrownBy(() -> resolver.colaboradorAutenticado()).isInstanceOf(AccessDeniedException.class);

        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated("colaborador-7", null, List.of()));
        assertThatThrownBy(() -> resolver.colaboradorAutenticado()).isInstanceOf(AccessDeniedException.class);
    }

    private static Colaborador colaborador() {
        return new Colaborador("Maria de Souza", "11144477735", LocalDate.of(1995, 6, 15), Sexo.FEMININO,
                EstadoCivil.SOLTEIRO, "01001000", "Praça da Sé", "100", null, "Sé", "São Paulo", "SP");
    }

    private static void autenticarComToken(Map<String, Object> claims) {
        Jwt jwt = new Jwt("token", Instant.now(), Instant.now().plusSeconds(300), Map.of("alg", "RS256"), claims);
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
    }
}
