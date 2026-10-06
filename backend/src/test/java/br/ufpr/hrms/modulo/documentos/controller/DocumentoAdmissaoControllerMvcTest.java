package br.ufpr.hrms.modulo.documentos.controller;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ufpr.hrms.modulo.documentos.DTO.DocumentoAdmissaoResponse;
import br.ufpr.hrms.modulo.documentos.model.TipoDocumentoAdmissao;
import br.ufpr.hrms.modulo.documentos.service.DocumentoAdmissaoService;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.multipart.MultipartFile;

@ExtendWith(MockitoExtension.class)
class DocumentoAdmissaoControllerMvcTest {

    @Mock
    private DocumentoAdmissaoService documentoAdmissaoService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new DocumentoAdmissaoController(documentoAdmissaoService))
                .build();
    }

    @Test
    void acceptsTheFormDataContractSentByTheFrontend() throws Exception {
        MockMultipartFile arquivo = new MockMultipartFile(
                "arquivo",
                "identidade.pdf",
                "application/pdf",
                "%PDF-1.7".getBytes(java.nio.charset.StandardCharsets.US_ASCII)
        );
        when(documentoAdmissaoService.enviar(eq(7L), eq(TipoDocumentoAdmissao.DOCUMENTO_IDENTIFICACAO),
                org.mockito.ArgumentMatchers.any(MultipartFile.class)))
                .thenReturn(new DocumentoAdmissaoResponse(
                        21L,
                        TipoDocumentoAdmissao.DOCUMENTO_IDENTIFICACAO,
                        "identidade.pdf",
                        "application/pdf",
                        8L,
                        Instant.parse("2026-10-03T17:00:00Z"),
                        "rh.operacional"
                ));

        mockMvc.perform(multipart("/api/admissoes/7/documentos")
                        .file(arquivo)
                        .param("tipo", "DOCUMENTO_IDENTIFICACAO"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(21));

        ArgumentCaptor<MultipartFile> captor = ArgumentCaptor.forClass(MultipartFile.class);
        verify(documentoAdmissaoService).enviar(
                eq(7L),
                eq(TipoDocumentoAdmissao.DOCUMENTO_IDENTIFICACAO),
                captor.capture()
        );
        org.assertj.core.api.Assertions.assertThat(captor.getValue().getOriginalFilename()).isEqualTo("identidade.pdf");
    }
}
