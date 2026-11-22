package br.ufpr.hrms.modulo.auditoria.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;

import br.ufpr.hrms.modulo.auditoria.DTO.PaginaEventosAuditoriaResponse;
import br.ufpr.hrms.modulo.auditoria.model.EventoAuditoria;
import br.ufpr.hrms.modulo.auditoria.repository.EventoAuditoriaRepository;
import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.model.EstadoCivil;
import br.ufpr.hrms.modulo.colaboradores.model.Sexo;
import br.ufpr.hrms.modulo.colaboradores.repository.ColaboradorRepository;
import br.ufpr.hrms.modulo.identidade.IdentidadeGateway;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

@ExtendWith(MockitoExtension.class)
class ConsultaAuditoriaServiceTest {

    @Mock
    private EventoAuditoriaRepository eventoAuditoriaRepository;

    @Mock
    private ColaboradorRepository colaboradorRepository;

    @Mock
    private IdentidadeGateway identidadeGateway;

    private ConsultaAuditoriaService service;

    @BeforeEach
    void setUp() {
        service = new ConsultaAuditoriaService(eventoAuditoriaRepository,
                new NomeAtorService(colaboradorRepository, identidadeGateway));
    }

    @Test
    void namesTheActorWhenTheAccountBelongsToAColaboradorAndCapsThePageSize() {
        PageRequest pagina = PageRequest.of(0, ConsultaAuditoriaService.TAMANHO_MAXIMO);
        when(eventoAuditoriaRepository.findAllByOrderByOcorridoEmDescIdDesc(pagina)).thenReturn(new PageImpl<>(List.of(
                new EventoAuditoria(Instant.parse("2026-11-21T13:00:00Z"), "sub-helena", "REABRIR_COMPETENCIA",
                        "StatusCompetenciaFluxoCalculo", 3L, "Faltou o adicional noturno do Bruno."),
                new EventoAuditoria(Instant.parse("2026-11-21T12:00:00Z"), "sistema", "COMPENSAR_DOCUMENTO",
                        "DocumentoAdmissao", 9L)), pagina, 2));
        Colaborador helena = new Colaborador("Helena Duarte Martins", "39053344705", LocalDate.of(1988, 4, 2),
                Sexo.FEMININO, EstadoCivil.CASADO, "01001000", "Praça da Sé", "1", null, "Sé", "São Paulo", "SP");
        helena.vincularIdentidade("sub-helena");
        when(colaboradorRepository.findAllByIdentidadeIdIn(anyCollection())).thenReturn(List.of(helena));

        PaginaEventosAuditoriaResponse resposta = service.listar(-3, 5000);

        assertThat(resposta.tamanho()).isEqualTo(ConsultaAuditoriaService.TAMANHO_MAXIMO);
        assertThat(resposta.totalItens()).isEqualTo(2);
        assertThat(resposta.itens().get(0).nomeAtor()).isEqualTo("Helena Duarte Martins");
        assertThat(resposta.itens().get(0).detalhe()).isEqualTo("Faltou o adicional noturno do Bruno.");
        assertThat(resposta.itens().get(1).nomeAtor()).isNull();
    }

    @Test
    void namesAnAccountWithoutLinkThroughItsTechnicalUsername() {
        String sub = "190984e0-a229-4c44-b5b9-b0f6860ee448";
        PageRequest pagina = PageRequest.of(0, 20);
        when(eventoAuditoriaRepository.findAllByOrderByOcorridoEmDescIdDesc(pagina)).thenReturn(new PageImpl<>(List.of(
                new EventoAuditoria(Instant.parse("2026-11-22T14:05:00Z"), sub, "ADMISSAO_CANCELADA",
                        "COLABORADOR", 13L)), pagina, 1));
        when(colaboradorRepository.findAllByIdentidadeIdIn(anyCollection())).thenReturn(List.of());
        when(identidadeGateway.usuarioPorId(sub)).thenReturn(new IdentidadeGateway.Usuario(sub, "colaborador-2", true));
        Colaborador rafael = new Colaborador("Rafael Moreira Santos", "39053344705", LocalDate.of(1992, 3, 9),
                Sexo.MASCULINO, EstadoCivil.SOLTEIRO, "01001000", "Praça da Sé", "1", null, "Sé", "São Paulo", "SP");
        when(colaboradorRepository.findById(2L)).thenReturn(Optional.of(rafael));

        assertThat(service.listar(0, 20).itens().get(0).nomeAtor()).isEqualTo("Rafael Moreira Santos");
    }
}
