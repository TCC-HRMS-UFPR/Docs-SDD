package br.ufpr.hrms.modulo.documentos.controller;

import br.ufpr.hrms.modulo.documentos.DTO.DocumentoAdmissaoResponse;
import br.ufpr.hrms.modulo.documentos.model.TipoDocumentoAdmissao;
import br.ufpr.hrms.modulo.documentos.service.DocumentoAdmissaoService;
import java.io.IOException;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

@RestController
@RequestMapping("/api/admissoes/{admissaoId}/documentos")
@PreAuthorize("hasAnyRole('FUNCIONARIO_RH', 'GESTOR_RH')")
public class DocumentoAdmissaoController {

    private final DocumentoAdmissaoService documentoAdmissaoService;

    public DocumentoAdmissaoController(DocumentoAdmissaoService documentoAdmissaoService) {
        this.documentoAdmissaoService = documentoAdmissaoService;
    }

    @GetMapping
    public ResponseEntity<List<DocumentoAdmissaoResponse>> listar(@PathVariable Long admissaoId) {
        return ResponseEntity.ok(documentoAdmissaoService.listar(admissaoId));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentoAdmissaoResponse> enviar(
            @PathVariable Long admissaoId,
            @RequestParam("tipo") TipoDocumentoAdmissao tipo,
            @RequestParam("arquivo") MultipartFile arquivo
    ) {
        return ResponseEntity.status(201).body(documentoAdmissaoService.enviar(admissaoId, tipo, arquivo));
    }

    @GetMapping("/{documentoId}/download")
    public ResponseEntity<StreamingResponseBody> baixar(
            @PathVariable Long admissaoId,
            @PathVariable Long documentoId
    ) {
        DocumentoAdmissaoService.DocumentoParaDownload documento = documentoAdmissaoService.baixar(admissaoId, documentoId);
        StreamingResponseBody corpo = outputStream -> {
            try (var conteudo = documento.conteudo()) {
                conteudo.transferTo(outputStream);
            } catch (IOException exception) {
                throw new IllegalStateException("Não foi possível transmitir o documento.", exception);
            }
        };

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(documento.tipoConteudo()))
                .contentLength(documento.tamanhoBytes())
                .header(HttpHeaders.CACHE_CONTROL, "no-store, private")
                .header("X-Content-Type-Options", "nosniff")
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(documento.nomeOriginal()).build().toString()
                )
                .body(corpo);
    }
}
