package br.ufpr.hrms.modulo.colaboradores.controller;

import br.ufpr.hrms.modulo.colaboradores.DTO.EstabelecimentoDTO;
import br.ufpr.hrms.modulo.colaboradores.service.EstabelecimentoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/estabelecimentos")
public class EstabelecimentoController {

    private final EstabelecimentoService service;

    public EstabelecimentoController(EstabelecimentoService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('FUNCIONARIO_RH', 'GESTOR_RH')")
    public ResponseEntity<List<EstabelecimentoDTO>> listar() {
        return ResponseEntity.ok(service.listarTodos());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('FUNCIONARIO_RH', 'GESTOR_RH')")
    public ResponseEntity<EstabelecimentoDTO> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(service.buscarPorId(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('GESTOR_RH')")
    public ResponseEntity<EstabelecimentoDTO> criar(@Valid @RequestBody EstabelecimentoDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(dto));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('GESTOR_RH')")
    public ResponseEntity<EstabelecimentoDTO> atualizar(@PathVariable Long id, @Valid @RequestBody EstabelecimentoDTO dto) {
        return ResponseEntity.ok(service.atualizar(id, dto));
    }
}
