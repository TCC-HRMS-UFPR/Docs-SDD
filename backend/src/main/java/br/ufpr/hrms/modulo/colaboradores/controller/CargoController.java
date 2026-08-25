package br.ufpr.hrms.modulo.colaboradores.controller;


import br.ufpr.hrms.modulo.colaboradores.DTO.CargoDTO;
import br.ufpr.hrms.modulo.colaboradores.service.CargoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cargos")
public class CargoController {

    private final CargoService service;

    public CargoController(CargoService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<CargoDTO>> listarCargos() {
        return ResponseEntity.ok(service.listarTodos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<CargoDTO> buscarCargo(@PathVariable Long id) {
        return ResponseEntity.ok(service.buscarPorId(id));
    }

    @PostMapping
    public ResponseEntity<CargoDTO> criarCargo(@Valid @RequestBody CargoDTO dto) {
        // O @Valid aciona o Jakarta Validation automaticamente!
        CargoDTO criado = service.criar(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(criado);
    }

    @PutMapping("/{id}")
    public ResponseEntity<CargoDTO> atualizarCargo(@PathVariable Long id, @Valid @RequestBody CargoDTO dto) {
        return ResponseEntity.ok(service.atualizar(id, dto));
    }
}