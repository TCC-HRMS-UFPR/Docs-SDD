package br.ufpr.hrms.modulo.folha_pagamento.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.model.EstadoCivil;
import br.ufpr.hrms.modulo.colaboradores.model.Sexo;
import br.ufpr.hrms.modulo.colaboradores.repository.ColaboradorRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

// Sem @Transactional: o vínculo é gravado em transação própria e precisa ver o colaborador já confirmado.
@SpringBootTest
class ColaboradorAutenticadoResolverIntegrationTest {

    private static final String CONTA_DO_SEED = "conta-do-seed";
    private static final String CONTA_ANTIGA = "conta-antiga-mesmo-numero";

    @Autowired
    private ColaboradorAutenticadoResolver resolver;

    @Autowired
    private ColaboradorRepository colaboradorRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private Long idColaborador;

    @BeforeEach
    void setUp() {
        Colaborador colaborador = new Colaborador("Maria de Souza", "39053344705", LocalDate.of(1995, 6, 15),
                Sexo.FEMININO, EstadoCivil.SOLTEIRO, "01001000", "Praça da Sé", "100", null, "Sé", "São Paulo", "SP");
        colaborador.efetivar();
        idColaborador = colaboradorRepository.saveAndFlush(colaborador).getId();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        colaboradorRepository.deleteById(idColaborador);
    }

    @Test
    void linksTheFirstAccountThatLogsInAndRefusesAnOldAccountWithTheSameNumber() {
        String username = ColaboradorAutenticadoResolver.PREFIXO_USERNAME + idColaborador;

        autenticar(CONTA_DO_SEED, username);
        assertThat(resolverNaTransacao()).isEqualTo(idColaborador);
        assertThat(colaboradorRepository.findById(idColaborador).orElseThrow().getIdentidadeId())
                .isEqualTo(CONTA_DO_SEED);

        // Uma conta antiga com o mesmo username (sobra de um reset) não vira este colaborador.
        autenticar(CONTA_ANTIGA, username);
        assertThatThrownBy(this::resolverNaTransacao).isInstanceOf(AccessDeniedException.class);

        // A conta vinculada continua resolvendo, mesmo que o username mude.
        autenticar(CONTA_DO_SEED, "outro-username");
        assertThat(resolverNaTransacao()).isEqualTo(idColaborador);
    }

    @Test
    void doesNotLinkAColaboradorWhoseAdmissionIsStillInProgress() {
        Colaborador emAdmissao = colaboradorRepository.saveAndFlush(new Colaborador("João da Silva", "52998224725",
                LocalDate.of(1990, 3, 10), Sexo.MASCULINO, EstadoCivil.CASADO, "01001000", "Praça da Sé", "200",
                null, "Sé", "São Paulo", "SP"));
        try {
            autenticar(CONTA_ANTIGA, ColaboradorAutenticadoResolver.PREFIXO_USERNAME + emAdmissao.getId());
            assertThatThrownBy(this::resolverNaTransacao).isInstanceOf(AccessDeniedException.class);
            assertThat(colaboradorRepository.findById(emAdmissao.getId()).orElseThrow().getIdentidadeId()).isNull();
        } finally {
            colaboradorRepository.deleteById(emAdmissao.getId());
        }
    }

    // Mesmo uso dos serviços de folha: transação somente leitura em volta do resolvedor.
    private Long resolverNaTransacao() {
        TransactionTemplate somenteLeitura = new TransactionTemplate(transactionManager);
        somenteLeitura.setReadOnly(true);
        return somenteLeitura.execute(status -> resolver.colaboradorAutenticado().getId());
    }

    private static void autenticar(String sub, String username) {
        Jwt jwt = new Jwt("token", Instant.now(), Instant.now().plusSeconds(300), Map.of("alg", "RS256"),
                Map.of("sub", sub, "preferred_username", username));
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
    }
}
