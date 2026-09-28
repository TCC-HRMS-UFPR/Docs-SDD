package br.ufpr.hrms.modulo.colaboradores.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ufpr.hrms.config.ApiExceptionHandler;
import br.ufpr.hrms.exception.FaixaSalarialInvalidaException;
import br.ufpr.hrms.modulo.colaboradores.DTO.CargoDTO;
import br.ufpr.hrms.modulo.colaboradores.service.CargoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

@ExtendWith(MockitoExtension.class)
class CargoControllerMvcTest {

    @Mock
    private CargoService service;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(new CargoController(service))
                .setControllerAdvice(new ApiExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void returnsAStandardBadRequestForAnInvalidSalaryRangeOnPost() throws Exception {
        when(service.criar(any())).thenThrow(new FaixaSalarialInvalidaException());

        mockMvc.perform(post("/api/cargos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload("3000.00", "3000.00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Faixa salarial inválida"));
    }

    @Test
    void returnsAStandardBadRequestForAnInvalidSalaryRangeOnPut() throws Exception {
        when(service.atualizar(org.mockito.ArgumentMatchers.eq(7L), any()))
                .thenThrow(new FaixaSalarialInvalidaException());

        mockMvc.perform(put("/api/cargos/7")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload("3500.00", "3000.00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Faixa salarial inválida"));
    }

    @Test
    void rejectsMissingSalaryLimitsBeforeCallingTheService() throws Exception {
        mockMvc.perform(post("/api/cargos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Analista de RH\"}"))
                .andExpect(status().isBadRequest());

        verify(service, never()).criar(any(CargoDTO.class));
    }

    private String payload(String piso, String teto) {
        return """
                {
                  "titulo": "Analista de RH",
                  "cbo": "2524-05",
                  "pisoSalarial": "%s",
                  "tetoSalarial": "%s",
                  "ativo": true
                }
                """.formatted(piso, teto);
    }
}
