package br.ufpr.hrms.contrato;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ufpr.hrms.config.SecurityConfiguration;
import br.ufpr.hrms.modulo.admissao.DTO.AdmissaoDetalheResponse;
import br.ufpr.hrms.modulo.admissao.DTO.ContratoAdmissaoResponse;
import br.ufpr.hrms.modulo.admissao.controller.AdmissaoController;
import br.ufpr.hrms.modulo.admissao.service.AdmissaoService;
import br.ufpr.hrms.modulo.colaboradores.DTO.ColaboradorAtivoDetalheResponse;
import br.ufpr.hrms.modulo.colaboradores.DTO.ContratoAtivoResponse;
import br.ufpr.hrms.modulo.colaboradores.controller.ColaboradorController;
import br.ufpr.hrms.modulo.colaboradores.model.EstadoCivil;
import br.ufpr.hrms.modulo.colaboradores.model.Sexo;
import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;
import br.ufpr.hrms.modulo.colaboradores.model.StatusContrato;
import br.ufpr.hrms.modulo.colaboradores.model.TipoContrato;
import br.ufpr.hrms.modulo.colaboradores.service.GestaoColaboradorService;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.CompetenciaResponse;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.FolhaPagamentoResponse;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.ValorCalculadoResponse;
import br.ufpr.hrms.modulo.folha_pagamento.controller.CompetenciaController;
import br.ufpr.hrms.modulo.folha_pagamento.controller.UploadController;
import br.ufpr.hrms.modulo.folha_pagamento.model.Mes;
import br.ufpr.hrms.modulo.folha_pagamento.model.StatusCompetencia;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoCompetencia;
import br.ufpr.hrms.modulo.folha_pagamento.service.CompetenciaService;
import br.ufpr.hrms.modulo.folha_pagamento.service.ProcessamentoFolhaService;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationFeature;

// Contrato entre backend e frontend: as respostas abaixo passam pelos controllers e pela serialização reais e
// ficam gravadas em frontend/src/testing/api/, onde os testes do Angular as usam no lugar de objetos escritos à mão.
// Se um DTO mudar, este teste falha até os exemplos serem regravados com ATUALIZAR_EXEMPLOS_API=true; aí os testes
// do frontend mostram quem quebrou.
@WebMvcTest(controllers = {
        AdmissaoController.class,
        ColaboradorController.class,
        CompetenciaController.class,
        UploadController.class
})
@ImportAutoConfiguration(ServletWebSecurityAutoConfiguration.class)
@Import(SecurityConfiguration.class)
class ExemplosApiFrontendMvcTest {

    private static final Path DESTINO = Path.of("..", "frontend", "src", "testing", "api");
    private static final ObjectMapper JSON = new ObjectMapper();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdmissaoService admissaoService;

    @MockitoBean
    private GestaoColaboradorService gestaoColaboradorService;

    @MockitoBean
    private CompetenciaService competenciaService;

    @MockitoBean
    private ProcessamentoFolhaService processamentoFolhaService;

    @Test
    void admissaoComContratoSalvo() throws Exception {
        when(admissaoService.buscar(7L)).thenReturn(new AdmissaoDetalheResponse(7L,
                StatusColaborador.ADMISSAO_EM_ANDAMENTO, "Maria de Souza", "11144477735", LocalDate.of(1995, 6, 15),
                Sexo.FEMININO, EstadoCivil.SOLTEIRO, null, "maria.souza@example.com", null, "01001000", "Praça da Sé",
                "100", null, "Sé", "São Paulo", "SP", List.of(),
                new ContratoAdmissaoResponse(12L, null, TipoContrato.CLT_PRAZO_INDETERMINADO, LocalDate.of(2026, 10, 1),
                        null, new BigDecimal("3500.00"), false, StatusContrato.EM_ADMISSAO, 8L, 9L, 10L)));

        conferir("admissao-detalhe.json", "/api/admissoes/7");
    }

    @Test
    void colaboradorAtivoComContrato() throws Exception {
        when(gestaoColaboradorService.buscarAtivo(3L)).thenReturn(new ColaboradorAtivoDetalheResponse(3L,
                "Camila Souza Oliveira", "34567891228", LocalDate.of(1994, 1, 25), Sexo.FEMININO, EstadoCivil.CASADO,
                "345678912", "camila.souza@exemplo.com", "41991110003", "80240000", "Rua Brigadeiro Franco", "730",
                "Casa 2", "Rebouças", "Curitiba", "PR",
                new ContratoAtivoResponse(3L, "MAT-00000003", TipoContrato.CLT_PRAZO_INDETERMINADO,
                        LocalDate.of(2021, 2, 1), null, new BigDecimal("8500.00"), false, 4L,
                        "Desenvolvedor(a) de Software", 3L, "Tecnologia", 2L, "40 horas semanais"),
                null));

        conferir("colaborador-detalhe.json", "/api/colaboradores/3");
    }

    @Test
    void competenciaFechadaDoSeed() throws Exception {
        when(competenciaService.buscar("FOLHA_PAGAMENTO", 2026, Mes.OUTUBRO, TipoCompetencia.ORDINARIA))
                .thenReturn(new CompetenciaResponse(2026, Mes.OUTUBRO, TipoCompetencia.ORDINARIA,
                        StatusCompetencia.FECHADA, new BigDecimal("67801.04"), 10, 4L));

        conferir("competencia.json", "/api/fluxos-calculo/FOLHA_PAGAMENTO/competencias/2026-10");
    }

    @Test
    void folhaDaCamilaEmAgosto() throws Exception {
        when(processamentoFolhaService.buscarFolha("FOLHA_PAGAMENTO", 2026, Mes.AGOSTO, TipoCompetencia.ORDINARIA,
                1L, "MAT-00000003")).thenReturn(new FolhaPagamentoResponse("MAT-00000003",
                List.of(valor("SALARIO", "8216.67"), valor("VALOR_HORAS_EXTRAS", "637.50"), valor("DSR", "122.60"),
                        valor("AUXILIO_EDUCACAO", "350.00"), valor("INSALUBRIDADE", "0.00")),
                List.of(valor("INSS", "988.09"), valor("IRRF", "1236.02"), valor("VALE_TRANSPORTE", "493.00")),
                List.of(valor("FGTS", "718.14")),
                List.of(valor("SALARIO_HORA", "42.5000000000")),
                new BigDecimal("9326.77"), new BigDecimal("2717.11"), new BigDecimal("6609.66")));

        conferir("folha-pagamento.json",
                "/api/fluxos-calculo/FOLHA_PAGAMENTO/competencias/2026-08/uploads/1/folhas/MAT-00000003");
    }

    private static ValorCalculadoResponse valor(String variavel, String valor) {
        return new ValorCalculadoResponse(variavel, new BigDecimal(valor));
    }

    private void conferir(String arquivo, String caminho) throws Exception {
        String resposta = mockMvc.perform(get(caminho).with(jwt().authorities(
                        new SimpleGrantedAuthority("ROLE_FUNCIONARIO_RH"), new SimpleGrantedAuthority("ROLE_GESTOR_RH"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String formatada = JSON.writer(SerializationFeature.INDENT_OUTPUT).writeValueAsString(JSON.readTree(resposta))
                + "\n";
        Path destino = DESTINO.resolve(arquivo);
        if (Boolean.parseBoolean(System.getenv("ATUALIZAR_EXEMPLOS_API"))) {
            Files.createDirectories(DESTINO);
            Files.writeString(destino, formatada, StandardCharsets.UTF_8);
        }
        assertThat(lerGravado(destino))
                .as("%s mudou; regrave com ATUALIZAR_EXEMPLOS_API=true e rode os testes do frontend", arquivo)
                .isEqualTo(JSON.readTree(resposta));
    }

    private static JsonNode lerGravado(Path destino) throws IOException {
        return Files.exists(destino) ? JSON.readTree(Files.readString(destino, StandardCharsets.UTF_8)) : null;
    }
}
