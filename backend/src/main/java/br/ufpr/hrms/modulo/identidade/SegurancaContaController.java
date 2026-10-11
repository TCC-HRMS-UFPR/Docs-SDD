package br.ufpr.hrms.modulo.identidade;

import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/conta/credenciais")
public class SegurancaContaController {
    private final SegurancaContaService service;
    public SegurancaContaController(SegurancaContaService service) { this.service = service; }

    @GetMapping
    public ResponseEntity<List<IdentidadeGateway.Credencial>> consultar(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.consultar(jwt.getSubject()));
    }
}
