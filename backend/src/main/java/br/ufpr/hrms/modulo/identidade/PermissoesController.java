package br.ufpr.hrms.modulo.identidade;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/colaboradores/{id}/perfis")
@PreAuthorize("hasRole('GESTOR_RH')")
public class PermissoesController {
    private final PermissoesService service;
    public PermissoesController(PermissoesService service) { this.service = service; }

    @GetMapping
    public PermissoesService.PerfisColaborador consultar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.consultar(id, jwt.getSubject());
    }
    @PutMapping("/{perfil}")
    public PermissoesService.PerfisColaborador atribuir(@PathVariable Long id, @PathVariable String perfil, @AuthenticationPrincipal Jwt jwt) {
        return service.alterar(id, perfil, true, jwt.getSubject());
    }
    @DeleteMapping("/{perfil}")
    public PermissoesService.PerfisColaborador remover(@PathVariable Long id, @PathVariable String perfil, @AuthenticationPrincipal Jwt jwt) {
        return service.alterar(id, perfil, false, jwt.getSubject());
    }
}
