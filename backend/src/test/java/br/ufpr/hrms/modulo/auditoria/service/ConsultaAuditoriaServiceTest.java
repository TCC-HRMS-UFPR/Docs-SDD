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
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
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

    @InjectMocks
    private ConsultaAuditoriaService service;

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
}
