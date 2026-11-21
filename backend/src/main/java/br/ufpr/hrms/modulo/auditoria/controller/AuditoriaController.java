package br.ufpr.hrms.modulo.auditoria.controller;

import br.ufpr.hrms.modulo.auditoria.DTO.PaginaEventosAuditoriaResponse;
import br.ufpr.hrms.modulo.auditoria.service.ConsultaAuditoriaService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auditoria/eventos")
@PreAuthorize("hasRole('GESTOR_RH')")
public class AuditoriaController {

    private final ConsultaAuditoriaService consultaAuditoriaService;

    public AuditoriaController(ConsultaAuditoriaService consultaAuditoriaService) {
        this.consultaAuditoriaService = consultaAuditoriaService;
    }

    // pagina começa em 0; tamanho limitado a 100.
    @GetMapping
    public ResponseEntity<PaginaEventosAuditoriaResponse> listar(
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamanho
    ) {
        return ResponseEntity.ok(consultaAuditoriaService.listar(pagina, tamanho));
    }
}
