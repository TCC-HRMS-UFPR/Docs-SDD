package br.ufpr.hrms.modulo.folha_pagamento.controller;

import br.ufpr.hrms.modulo.folha_pagamento.DTO.VariavelRequest;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.VariavelResponse;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel;
import br.ufpr.hrms.modulo.folha_pagamento.service.MotorService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

// Variáveis e cálculos de um fluxo: RH consulta, só GESTOR_RH altera.
@RestController
@RequestMapping("/api/fluxos-calculo/{fluxo}/variaveis")
public class VariavelController {

    private final MotorService motorService;

    public VariavelController(MotorService motorService) {
        this.motorService = motorService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('FUNCIONARIO_RH', 'GESTOR_RH')")
    public ResponseEntity<List<VariavelResponse>> listar(
            @PathVariable String fluxo,
            @RequestParam(required = false) TipoVariavel tipo
    ) {
        return ResponseEntity.ok(motorService.listar(fluxo, tipo));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('FUNCIONARIO_RH', 'GESTOR_RH')")
    public ResponseEntity<VariavelResponse> buscar(@PathVariable String fluxo, @PathVariable Long id) {
        return ResponseEntity.ok(motorService.buscar(fluxo, id));
    }

    @PostMapping
    @PreAuthorize("hasRole('GESTOR_RH')")
    public ResponseEntity<VariavelResponse> criar(
            @PathVariable String fluxo,
            @Valid @RequestBody VariavelRequest request
    ) {
        VariavelResponse criada = motorService.criar(fluxo, request);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(criada.id()).toUri()).body(criada);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('GESTOR_RH')")
    public ResponseEntity<VariavelResponse> atualizar(
            @PathVariable String fluxo,
            @PathVariable Long id,
            @Valid @RequestBody VariavelRequest request
    ) {
        return ResponseEntity.ok(motorService.atualizar(fluxo, id, request));
    }

    // Exclusão lógica.
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('GESTOR_RH')")
    public ResponseEntity<Void> excluir(@PathVariable String fluxo, @PathVariable Long id) {
        motorService.excluir(fluxo, id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/obrigatoriedade")
    @PreAuthorize("hasRole('GESTOR_RH')")
    public ResponseEntity<VariavelResponse> alternarObrigatoriedade(@PathVariable String fluxo, @PathVariable Long id) {
        return ResponseEntity.ok(motorService.alternarObrigatoriedade(fluxo, id));
    }
}
