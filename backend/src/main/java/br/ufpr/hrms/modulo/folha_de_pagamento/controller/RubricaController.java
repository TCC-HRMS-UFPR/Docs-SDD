package br.ufpr.hrms.modulo.folha_de_pagamento.controller;

import br.ufpr.hrms.modulo.folha_de_pagamento.DTO.RubricaDTO;
import br.ufpr.hrms.modulo.folha_de_pagamento.service.RubricaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rubricas")
public class RubricaController {

    private final RubricaService service;

    public RubricaController(RubricaService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('FUNCIONARIO_RH', 'GESTOR_RH')")
    public ResponseEntity<List<RubricaDTO>> listar() {
        return ResponseEntity.ok(service.listarTodos());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('FUNCIONARIO_RH', 'GESTOR_RH')")
    public ResponseEntity<RubricaDTO> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(service.buscarPorId(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('GESTOR_RH')")
    public ResponseEntity<RubricaDTO> criar(@Valid @RequestBody RubricaDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(dto));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('GESTOR_RH')")
    public ResponseEntity<RubricaDTO> atualizar(@PathVariable Long id, @Valid @RequestBody RubricaDTO dto) {
        return ResponseEntity.ok(service.atualizar(id, dto));
    }
}
