package br.ufpr.hrms.modulo.folha_pagamento.controller;

import br.ufpr.hrms.modulo.folha_pagamento.DTO.FluxoCalculoResponse;
import br.ufpr.hrms.modulo.folha_pagamento.service.MotorService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Fluxos são criados no setup: somente leitura.
@RestController
@RequestMapping("/api/fluxos-calculo")
@PreAuthorize("hasAnyRole('FUNCIONARIO_RH', 'GESTOR_RH')")
public class FluxoCalculoController {

    private final MotorService motorService;

    public FluxoCalculoController(MotorService motorService) {
        this.motorService = motorService;
    }

    @GetMapping
    public ResponseEntity<List<FluxoCalculoResponse>> listar() {
        return ResponseEntity.ok(motorService.listarFluxos());
    }

    @GetMapping("/{fluxo}")
    public ResponseEntity<FluxoCalculoResponse> buscar(@PathVariable String fluxo) {
        return ResponseEntity.ok(motorService.consultarFluxo(fluxo));
    }
}
