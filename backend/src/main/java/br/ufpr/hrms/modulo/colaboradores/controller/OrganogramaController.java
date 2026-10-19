package br.ufpr.hrms.modulo.colaboradores.controller;

import br.ufpr.hrms.modulo.colaboradores.DTO.OrganogramaResponse;
import br.ufpr.hrms.modulo.colaboradores.DTO.OrganogramaResponse.ColaboradorInstitucional;
import br.ufpr.hrms.modulo.colaboradores.service.OrganogramaService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/organograma")
@PreAuthorize("hasAnyRole('FUNCIONARIO', 'GESTOR', 'FUNCIONARIO_RH', 'GESTOR_RH')")
public class OrganogramaController {
    private final OrganogramaService organograma;

    public OrganogramaController(OrganogramaService organograma) {
        this.organograma = organograma;
    }

    @GetMapping
    public ResponseEntity<OrganogramaResponse> consultar() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(organograma.consultar());
    }

    @GetMapping("/colaboradores/{id}")
    public ResponseEntity<ColaboradorInstitucional> buscarPerfil(@PathVariable Long id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(organograma.buscarPerfil(id));
    }
}
