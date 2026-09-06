package br.ufpr.hrms.modulo.colaboradores.controller;

import br.ufpr.hrms.modulo.colaboradores.DTO.JornadaTrabalhoDTO;
import br.ufpr.hrms.modulo.colaboradores.service.JornadaTrabalhoService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/jornadas-trabalho")
public class JornadaTrabalhoController {

    private final JornadaTrabalhoService service;

    public JornadaTrabalhoController(JornadaTrabalhoService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<JornadaTrabalhoDTO>> listar() {
        return ResponseEntity.ok(service.listarTodos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<JornadaTrabalhoDTO> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(service.buscarPorId(id));
    }

    @PostMapping
    public ResponseEntity<JornadaTrabalhoDTO> criar(@Valid @RequestBody JornadaTrabalhoDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<JornadaTrabalhoDTO> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody JornadaTrabalhoDTO dto
    ) {
        return ResponseEntity.ok(service.atualizar(id, dto));
    }
}
