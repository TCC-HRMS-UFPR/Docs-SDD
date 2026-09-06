package br.ufpr.hrms.modulo.admissao.controller;

import br.ufpr.hrms.modulo.admissao.DTO.AdmissaoCriadaResponse;
import br.ufpr.hrms.modulo.admissao.DTO.AdmissaoCanceladaResponse;
import br.ufpr.hrms.modulo.admissao.DTO.CriarAdmissaoRequest;
import br.ufpr.hrms.modulo.admissao.DTO.DisponibilidadeCpfResponse;
import br.ufpr.hrms.modulo.admissao.service.AdmissaoService;
import br.ufpr.hrms.modulo.admissao.validation.CpfValido;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/admissoes")
public class AdmissaoController {

    private final AdmissaoService admissaoService;

    public AdmissaoController(AdmissaoService admissaoService) {
        this.admissaoService = admissaoService;
    }

    @GetMapping("/disponibilidade-cpf")
    public ResponseEntity<DisponibilidadeCpfResponse> verificarDisponibilidadeCpf(
            @RequestParam @NotBlank @CpfValido String cpf
    ) {
        return ResponseEntity.ok(admissaoService.verificarDisponibilidadeCpf(cpf));
    }

    @PostMapping
    public ResponseEntity<AdmissaoCriadaResponse> iniciar(@Valid @RequestBody CriarAdmissaoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(admissaoService.iniciar(request));
    }

    @PostMapping("/{id}/cancelamento")
    public ResponseEntity<AdmissaoCanceladaResponse> cancelar(@PathVariable Long id) {
        return ResponseEntity.ok(admissaoService.cancelar(id));
    }
}
