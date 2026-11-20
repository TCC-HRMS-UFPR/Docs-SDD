package br.ufpr.hrms.modulo.assistente;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Validator;
import java.io.IOException;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/assistente")
public class AssistenteController {
    private final AssistenteService service;
    private final Validator validator;
    public AssistenteController(AssistenteService service, Validator validator) { this.service = service; this.validator = validator; }

    @PostMapping(value = "/mensagens", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAnyRole('FUNCIONARIO_RH', 'GESTOR_RH')")
    public ResponseEntity<AssistenteDtos.Resposta> mensagem(HttpServletRequest request, Authentication authentication) throws IOException {
        // Leitura limitada antes da desserialização, inclusive corpos chunked sem Content-Length.
        byte[] bytes = request.getInputStream().readNBytes(65537);
        if (bytes.length > 65536) throw new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE, "A mensagem e o contexto devem ter no máximo 64 KiB.");
        AssistenteDtos.Mensagem pedido;
        try {
            pedido = AssistenteJson.MAPPER.readValue(bytes, AssistenteDtos.Mensagem.class);
        } catch (RuntimeException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mensagem ou contexto inválido.");
        }
        if (pedido == null || !validator.validate(pedido).isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Verifique mensagem, histórico e limites do catálogo.");
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.responder(authentication.getName(), pedido));
    }
}
